import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, ElementRef, inject, output, signal, viewChild } from '@angular/core';
import { FormField, submit } from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Book } from '../../../model/book';
import { BookService } from '../../../services/book.service';
import { FormDialogComponent } from '../../../shared/components/form-dialog/form-dialog.component';
import { errorMessage } from '../../../shared/http-error';
import { CategoryStore } from '../../../store/category.store';
import { createBookForm, emptyBookForm } from '../../forms/book.form';

export interface BookDialogResult {
  outcome: 'created' | 'updated' | 'cancelled' | 'missing';
  /** Mensaje del servidor cuando el libro ya no existe (404). */
  message?: string;
}

interface CategoryOption {
  id: string;
  label: string;
}

/** Alta y edición de un libro. El padre provee CategoryStore y llama a open(libro | null). */
@Component({
  selector: 'app-book-dialog',
  imports: [FormField, FormDialogComponent, RouterLink],
  templateUrl: './book-dialog.component.html',
  styleUrl: './book-dialog.component.css',
})
export class BookDialogComponent {
  private readonly bookService = inject(BookService);
  private readonly categoryStore = inject(CategoryStore);

  readonly closed = output<BookDialogResult>();

  private readonly frame = viewChild.required(FormDialogComponent);
  private readonly titleInput = viewChild.required<ElementRef<HTMLInputElement>>('titleInput');

  protected readonly formModel = signal(emptyBookForm());
  protected readonly bookForm = createBookForm(this.formModel);
  protected readonly editing = signal<Book | null>(null);
  protected readonly saving = signal(false);
  protected readonly serverError = signal('');
  protected readonly title = computed(() => (this.editing() ? 'Editar libro' : 'Nuevo libro'));

  /**
   * Categorías activas por nombre; al editar, también la categoría actual del libro si está
   * inactiva, marcada "(inactiva)", para no obligar a cambiarla.
   */
  protected readonly categoryOptions = computed<CategoryOption[]>(() => {
    const resource = this.categoryStore.categoriesResource;
    const all = resource.hasValue() ? resource.value() : [];
    const current = this.editing()?.idCategory;
    return all
      .filter((c) => c.enabledCategory || c.idCategory === current)
      .sort((a, b) => a.nameCategory.localeCompare(b.nameCategory, 'es'))
      .map((c) => ({
        id: String(c.idCategory),
        label: c.enabledCategory ? c.nameCategory : `${c.nameCategory} (inactiva)`,
      }));
  });
  protected readonly categoriesLoading = this.categoryStore.$loading;

  private result: BookDialogResult = { outcome: 'cancelled' };

  open(book: Book | null): void {
    this.editing.set(book);
    this.serverError.set('');
    this.result = { outcome: 'cancelled' };
    this.formModel.set(
      book
        ? {
            title: book.title,
            author: book.author,
            isbn: book.isbn,
            idCategory: String(book.idCategory),
            available: book.available,
          }
        : emptyBookForm(),
    );
    this.bookForm().reset();
    this.frame().open();
    this.titleInput().nativeElement.focus();
  }

  protected save(event: Event): void {
    event.preventDefault();
    if (this.saving()) {
      return;
    }
    submit(this.bookForm, async () => {
      const value = this.formModel();
      const editing = this.editing();
      const body: Book = {
        title: value.title.trim(),
        author: value.author.trim(),
        isbn: value.isbn.trim(),
        idCategory: Number(value.idCategory),
        available: value.available,
      };
      this.saving.set(true);
      this.serverError.set('');
      try {
        if (editing) {
          await firstValueFrom(this.bookService.update(editing.idBook!, { ...body, idBook: editing.idBook }));
          this.close({ outcome: 'updated' });
        } else {
          await firstValueFrom(this.bookService.save(body));
          this.close({ outcome: 'created' });
        }
      } catch (error) {
        this.handleError(error);
      } finally {
        this.saving.set(false);
      }
    });
  }

  protected cancel(): void {
    this.close({ outcome: 'cancelled' });
  }

  // Escape, "Cerrar" y el clic en el fondo cierran el marco con el resultado por defecto (cancelado)
  protected onClose(): void {
    this.closed.emit(this.result);
  }

  // Solo tras escribir en el campo, como en Categorías y Clientes
  protected showError(field: { touched(): boolean; dirty(): boolean; invalid(): boolean }): boolean {
    return field.touched() && field.dirty() && field.invalid();
  }

  private handleError(error: unknown): void {
    const message = errorMessage(error);
    if (error instanceof HttpErrorResponse && error.status === 404) {
      // Libro borrado en otra parte: "ID NOT FOUND" (CRUDImpl.findById). Si no, falta la categoría.
      if (message.startsWith('ID NOT FOUND')) {
        this.close({ outcome: 'missing', message });
        return;
      }
      this.categoryStore.reload();
    }
    // 400, 409 (ISBN) y 404 de categoría: el diálogo sigue abierto con lo escrito
    this.serverError.set(message);
  }

  private close(result: BookDialogResult): void {
    this.result = result;
    this.frame().close();
  }
}
