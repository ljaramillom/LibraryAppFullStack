import { Component, computed, effect, ElementRef, inject, signal, viewChild } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Book } from '../../model/book';
import { Category } from '../../model/category';
import { BookService } from '../../services/book.service';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { PagerComponent } from '../../shared/components/pager/pager.component';
import { errorMessage } from '../../shared/http-error';
import { normalizeText } from '../../shared/text';
import { BookStore } from '../../store/book.store';
import { CategoryStore } from '../../store/category.store';
import { BookDialogComponent, BookDialogResult } from './book-dialog/book-dialog.component';

const PAGE_SIZES = [10, 20];

/** ISBN comparable: sin guiones ni espacios. */
const compactIsbn = (value: string) => normalizeText(value).replace(/[\s-]/g, '');

@Component({
  selector: 'app-book',
  imports: [BookDialogComponent, ConfirmDialogComponent, PagerComponent],
  // Instancias por pantalla: cada visita vuelve a cargar libros y categorías
  providers: [BookStore, CategoryStore],
  templateUrl: './book.component.html',
  styleUrl: './book.component.css',
})
export class BookComponent {
  private readonly bookService = inject(BookService);
  private readonly bookStore = inject(BookStore);
  private readonly categoryStore = inject(CategoryStore);

  private readonly searchInput = viewChild.required<ElementRef<HTMLInputElement>>('searchInput');
  private readonly bookDialog = viewChild.required(BookDialogComponent);
  private readonly confirmDialog = viewChild.required(ConfirmDialogComponent);

  protected readonly pageSizes = PAGE_SIZES;
  protected readonly term = signal('');
  protected readonly categoryFilter = signal('');
  protected readonly page = signal(1);
  protected readonly pageSize = signal(PAGE_SIZES[0]);
  protected readonly status = signal('');
  protected readonly editingId = signal<number | null>(null);
  protected readonly pendingDelete = signal<Book | null>(null);
  private opener: HTMLElement | null = null;

  // value() lanza si el recurso está en error: se lee solo cuando hay valor
  private readonly books = computed(() => {
    const resource = this.bookStore.booksResource;
    const list = resource.hasValue() ? resource.value() : [];
    return [...list].sort((a, b) => a.title.localeCompare(b.title, 'es'));
  });

  /** Todas las categorías (activas e inactivas) por nombre, para el filtro y la columna. */
  protected readonly categories = computed(() => {
    const resource = this.categoryStore.categoriesResource;
    const list = resource.hasValue() ? resource.value() : [];
    return [...list].sort((a, b) => a.nameCategory.localeCompare(b.nameCategory, 'es'));
  });

  private readonly categoryById = computed(
    () => new Map<number, Category>(this.categories().map((c) => [c.idCategory!, c])),
  );

  protected readonly filtered = computed(() => {
    const term = normalizeText(this.term());
    const compactTerm = compactIsbn(this.term());
    const category = this.categoryFilter();
    return this.books().filter((book) => {
      if (category && String(book.idCategory) !== category) {
        return false;
      }
      if (!term) {
        return true;
      }
      return (
        [book.title, book.author, book.isbn].some((value) => normalizeText(value).includes(term)) ||
        (!!compactTerm && compactIsbn(book.isbn).includes(compactTerm))
      );
    });
  });

  protected readonly rows = computed(() => {
    const start = (this.page() - 1) * this.pageSize();
    return this.filtered().slice(start, start + this.pageSize());
  });

  protected readonly loadingFirstTime = computed(() => this.bookStore.$loading() && this.books().length === 0);
  protected readonly loadError = computed(() => {
    const error = this.bookStore.$error();
    return error ? errorMessage(error) : '';
  });
  protected readonly hasBooks = computed(() => this.books().length > 0);

  constructor() {
    // Si un borrado o un filtro dejan la página vacía, ir a la última página con filas
    effect(() => {
      const pages = Math.max(1, Math.ceil(this.filtered().length / this.pageSize()));
      if (this.page() > pages) {
        this.page.set(pages);
      }
    });
  }

  /** Nombre de la categoría; null si aún no cargó o no existe. */
  protected categoryName(book: Book): string | null {
    return this.categoryById().get(book.idCategory)?.nameCategory ?? null;
  }

  protected onSearch(event: Event): void {
    this.term.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }

  protected onCategoryFilter(event: Event): void {
    this.categoryFilter.set((event.target as HTMLSelectElement).value);
    this.page.set(1);
  }

  protected openCreate(event: Event): void {
    this.opener = event.currentTarget as HTMLElement;
    this.editingId.set(null);
    this.bookDialog().open(null);
  }

  protected openEdit(book: Book, event: Event): void {
    this.opener = event.currentTarget as HTMLElement;
    this.editingId.set(book.idBook!);
    this.bookDialog().open(book);
  }

  protected onBookDialogClosed(result: BookDialogResult): void {
    switch (result.outcome) {
      case 'created':
        this.status.set('Libro creado.');
        break;
      case 'updated':
        this.status.set('Libro actualizado.');
        break;
      case 'missing':
        this.status.set(result.message ?? 'El libro ya no existe.');
        break;
    }
    if (result.outcome !== 'cancelled') {
      this.bookStore.reload();
    }
    this.editingId.set(null);
    this.restoreFocus();
  }

  protected askDelete(book: Book, event: Event): void {
    this.opener = event.currentTarget as HTMLElement;
    this.pendingDelete.set(book);
    this.confirmDialog().open();
  }

  protected async onDeleteClosed(confirmed: boolean): Promise<void> {
    const book = this.pendingDelete();
    if (!confirmed || !book) {
      this.pendingDelete.set(null);
      this.restoreFocus();
      return;
    }
    try {
      await firstValueFrom(this.bookService.delete(book.idBook!));
      this.status.set('Libro eliminado.');
      this.bookStore.reload();
      this.opener = null;
    } catch (error) {
      // 409: el libro aparece en reservas; la fila se queda
      this.status.set(errorMessage(error));
    } finally {
      this.pendingDelete.set(null);
      this.restoreFocus();
    }
  }

  protected retry(): void {
    this.bookStore.reload();
    this.categoryStore.reload();
  }

  // Al botón que abrió el diálogo; si su fila ya no existe, a la búsqueda
  private restoreFocus(): void {
    if (this.opener?.isConnected) {
      this.opener.focus();
    } else {
      this.searchInput().nativeElement.focus();
    }
    this.opener = null;
  }
}
