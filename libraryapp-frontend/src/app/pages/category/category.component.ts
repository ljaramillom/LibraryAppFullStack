import { Component, computed, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormField, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Category } from '../../model/category';
import { CategoryService } from '../../services/category.service';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { errorMessage } from '../../shared/http-error';
import { BookStore } from '../../store/book.store';
import { CategoryStore } from '../../store/category.store';
import { createCategoryForm, emptyCategoryForm } from '../forms/category.form';

@Component({
  selector: 'app-category',
  imports: [FormField, ConfirmDialogComponent],
  // Instancias por pantalla: cada visita vuelve a cargar categorías y libros
  providers: [CategoryStore, BookStore],
  templateUrl: './category.component.html',
  styleUrl: './category.component.css',
})
export class CategoryComponent {
  private readonly categoryService = inject(CategoryService);
  protected readonly categoryStore = inject(CategoryStore);
  private readonly bookStore = inject(BookStore);

  private readonly nameInput = viewChild.required<ElementRef<HTMLInputElement>>('nameInput');
  private readonly tableCard = viewChild.required<ElementRef<HTMLElement>>('tableCard');
  private readonly confirmDialog = viewChild.required(ConfirmDialogComponent);

  // Formulario lateral (alta y edición)
  protected readonly formModel = signal(emptyCategoryForm());
  protected readonly categoryForm = createCategoryForm(this.formModel);
  protected readonly editing = signal<Category | null>(null);
  protected readonly saving = signal(false);
  protected readonly formError = signal('');

  // Acciones de la tabla
  protected readonly togglingId = signal<number | null>(null);
  protected readonly pendingDelete = signal<Category | null>(null);
  protected readonly status = signal('');
  private deleteTrigger: HTMLElement | null = null;

  // value() lanza si el recurso está en error: se lee solo cuando hay valor
  protected readonly categories = computed(() => {
    const resource = this.categoryStore.categoriesResource;
    const list = resource.hasValue() ? resource.value() : [];
    return [...list].sort((a, b) => a.nameCategory.localeCompare(b.nameCategory, 'es'));
  });
  protected readonly loadingFirstTime = computed(
    () => this.categoryStore.$loading() && this.categories().length === 0,
  );
  protected readonly loadError = computed(() => {
    const error = this.categoryStore.$error();
    return error ? errorMessage(error) : '';
  });

  /** idCategory → número de libros; null mientras los libros cargan o si fallaron. */
  protected readonly bookCounts = computed<Map<number, number> | null>(() => {
    const resource = this.bookStore.booksResource;
    if (this.bookStore.$loading() || this.bookStore.$error() || !resource.hasValue()) {
      return null;
    }
    const counts = new Map<number, number>();
    for (const book of resource.value()) {
      counts.set(book.idCategory, (counts.get(book.idCategory) ?? 0) + 1);
    }
    return counts;
  });

  protected readonly formTitle = computed(() => (this.editing() ? 'Editar categoría' : 'Nueva categoría'));

  // Solo tras escribir en el campo: al volver el foco a un formulario vacío no se marca error
  protected showError(field: { touched(): boolean; dirty(): boolean; invalid(): boolean }): boolean {
    return field.touched() && field.dirty() && field.invalid();
  }

  protected countFor(category: Category): number | null {
    const counts = this.bookCounts();
    return counts === null ? null : (counts.get(category.idCategory!) ?? 0);
  }

  protected deleteLabel(category: Category): string {
    const count = this.countFor(category);
    if (count) {
      return `Eliminar ${category.nameCategory} (tiene ${count} ${count === 1 ? 'libro' : 'libros'}; no se puede eliminar)`;
    }
    return `Eliminar ${category.nameCategory}`;
  }

  protected save(event: Event): void {
    event.preventDefault();
    if (this.saving()) {
      return;
    }
    submit(this.categoryForm, async () => {
      const value = this.formModel();
      const editing = this.editing();
      const body: Category = {
        nameCategory: value.nameCategory.trim(),
        descriptionCategory: value.descriptionCategory.trim(),
        enabledCategory: value.enabledCategory,
      };
      this.saving.set(true);
      this.formError.set('');
      try {
        if (editing) {
          await firstValueFrom(this.categoryService.update(editing.idCategory!, { ...body, idCategory: editing.idCategory }));
          this.status.set('Categoría actualizada.');
        } else {
          await firstValueFrom(this.categoryService.save(body));
          this.status.set('Categoría creada.');
        }
        this.resetForm();
        this.categoryStore.reload();
      } catch (error) {
        this.formError.set(errorMessage(error));
      } finally {
        this.saving.set(false);
      }
    });
  }

  protected startEdit(category: Category): void {
    this.editing.set(category);
    this.formError.set('');
    this.formModel.set({
      nameCategory: category.nameCategory,
      descriptionCategory: category.descriptionCategory,
      enabledCategory: category.enabledCategory,
    });
    this.categoryForm().reset();
    this.nameInput().nativeElement.focus();
  }

  /** "Limpiar": vacía el formulario y, si se estaba editando, cancela la edición. */
  protected clear(event: Event): void {
    event.preventDefault();
    this.resetForm();
  }

  protected async toggle(category: Category, event: Event): Promise<void> {
    const checkbox = event.target as HTMLInputElement;
    this.togglingId.set(category.idCategory!);
    try {
      await firstValueFrom(
        this.categoryService.update(category.idCategory!, { ...category, enabledCategory: !category.enabledCategory }),
      );
      this.status.set(
        `${category.nameCategory}: ${category.enabledCategory ? 'desactivada' : 'activada'}.`,
      );
    } catch (error) {
      checkbox.checked = category.enabledCategory;
      this.status.set(errorMessage(error));
    } finally {
      this.togglingId.set(null);
      this.categoryStore.reload();
    }
  }

  protected askDelete(category: Category, event: Event): void {
    this.deleteTrigger = event.currentTarget as HTMLElement;
    this.pendingDelete.set(category);
    this.confirmDialog().open();
  }

  protected async onDeleteClosed(confirmed: boolean): Promise<void> {
    const category = this.pendingDelete();
    this.pendingDelete.set(null);
    if (!confirmed || !category) {
      this.deleteTrigger?.focus();
      return;
    }
    try {
      await firstValueFrom(this.categoryService.delete(category.idCategory!));
      if (this.editing()?.idCategory === category.idCategory) {
        this.resetForm(false);
      }
      this.status.set('Categoría eliminada.');
      this.categoryStore.reload();
      this.tableCard().nativeElement.focus();
    } catch (error) {
      this.status.set(errorMessage(error));
      this.deleteTrigger?.focus();
    }
  }

  protected retry(): void {
    this.categoryStore.reload();
    this.bookStore.reload();
  }

  private resetForm(focusName = true): void {
    this.editing.set(null);
    this.formError.set('');
    this.formModel.set(emptyCategoryForm());
    this.categoryForm().reset();
    if (focusName) {
      this.nameInput().nativeElement.focus();
    }
  }
}
