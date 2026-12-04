import { HttpErrorResponse } from '@angular/common/http';
import { afterNextRender, Component, computed, ElementRef, inject, Injector, signal, viewChild } from '@angular/core';
import { submit } from '@angular/forms/signals';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Book } from '../../../model/book';
import { Category } from '../../../model/category';
import { Client } from '../../../model/client';
import { BookService } from '../../../services/book.service';
import { ReservationService } from '../../../services/reservation.service';
import { FlashStatus } from '../../../shared/flash-status';
import { errorMessage } from '../../../shared/http-error';
import { normalizeText } from '../../../shared/text';
import { BookStore } from '../../../store/book.store';
import { CategoryStore } from '../../../store/category.store';
import { ClientStore } from '../../../store/client.store';
import { createReservationForm, emptyReservationForm } from '../../forms/reservation.form';
import { ClientComboboxComponent } from './client-combobox/client-combobox.component';

@Component({
  selector: 'app-reservation-new',
  imports: [ClientComboboxComponent, RouterLink],
  // Instancias por pantalla: la disponibilidad de los libros se lee al entrar
  providers: [ClientStore, BookStore, CategoryStore],
  templateUrl: './reservation-new.component.html',
  styleUrl: './reservation-new.component.css',
})
export class ReservationNewComponent {
  private readonly reservationService = inject(ReservationService);
  private readonly bookService = inject(BookService);
  private readonly clientStore = inject(ClientStore);
  private readonly bookStore = inject(BookStore);
  private readonly categoryStore = inject(CategoryStore);
  private readonly router = inject(Router);
  private readonly flash = inject(FlashStatus);
  private readonly injector = inject(Injector);

  private readonly bookFilter = viewChild.required<ElementRef<HTMLInputElement>>('bookFilter');
  private readonly chipList = viewChild<ElementRef<HTMLElement>>('chipList');

  protected readonly formModel = signal(emptyReservationForm());
  protected readonly reservationForm = createReservationForm(this.formModel);
  protected readonly term = signal('');
  protected readonly saving = signal(false);
  protected readonly serverError = signal('');

  // value() lanza si el recurso está en error: se lee solo cuando hay valor
  protected readonly clients = computed<Client[]>(() => {
    const resource = this.clientStore.clientsResource;
    return resource.hasValue() ? resource.value() : [];
  });
  protected readonly clientsLoading = computed(() => this.clientStore.$loading() && !this.clients().length);

  private readonly books = computed<Book[]>(() => {
    const resource = this.bookStore.booksResource;
    const list = resource.hasValue() ? resource.value() : [];
    return [...list].sort((a, b) => a.title.localeCompare(b.title, 'es'));
  });
  protected readonly booksLoading = computed(() => this.bookStore.$loading() && !this.books().length);
  protected readonly booksError = computed(() => {
    const error = this.bookStore.$error();
    return error ? errorMessage(error) : '';
  });
  protected readonly hasBooks = computed(() => this.books().length > 0);

  private readonly bookById = computed(() => new Map<number, Book>(this.books().map((b) => [b.idBook!, b])));
  private readonly categoryById = computed(() => {
    const resource = this.categoryStore.categoriesResource;
    const list = resource.hasValue() ? resource.value() : [];
    return new Map<number, Category>(list.map((c) => [c.idCategory!, c]));
  });

  protected readonly visibleBooks = computed(() => {
    const term = normalizeText(this.term());
    if (!term) {
      return this.books();
    }
    return this.books().filter((b) => normalizeText(`${b.title} ${b.author}`).includes(term));
  });

  protected readonly selectedIds = computed(() => this.formModel().bookIds);
  /** Libros elegidos en el orden de selección (los filtrados fuera de la lista también). */
  protected readonly selectedBooks = computed(() =>
    this.selectedIds()
      .map((id) => this.bookById().get(id))
      .filter((b): b is Book => !!b),
  );
  protected readonly selectedSummary = computed(() => {
    const n = this.selectedIds().length;
    if (!n) {
      return 'Ningún libro seleccionado';
    }
    return n === 1 ? '1 libro seleccionado' : `${n} libros seleccionados`;
  });

  protected readonly canSubmit = computed(() => this.reservationForm().valid() && !this.saving());

  protected isSelected(book: Book): boolean {
    return this.selectedIds().includes(book.idBook!);
  }

  protected categoryName(book: Book): string {
    return this.categoryById().get(book.idCategory)?.nameCategory ?? '—';
  }

  protected setClient(idClient: number | null): void {
    this.formModel.update((m) => ({ ...m, idClient }));
    this.serverError.set('');
  }

  protected onBookFilter(event: Event): void {
    this.term.set((event.target as HTMLInputElement).value);
  }

  protected toggle(book: Book, event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    const id = book.idBook!;
    this.formModel.update((m) => ({
      ...m,
      bookIds: checked ? [...m.bookIds.filter((x) => x !== id), id] : m.bookIds.filter((x) => x !== id),
    }));
    this.serverError.set('');
  }

  /** Quita un chip y lleva el foco al chip siguiente, o al filtro si no quedan. */
  protected removeChip(book: Book, index: number): void {
    this.formModel.update((m) => ({ ...m, bookIds: m.bookIds.filter((x) => x !== book.idBook) }));
    afterNextRender(
      () => {
        const buttons = this.chipList()?.nativeElement.querySelectorAll<HTMLButtonElement>('button') ?? [];
        const next = buttons[Math.min(index, buttons.length - 1)];
        (next ?? this.bookFilter().nativeElement).focus();
      },
      { injector: this.injector },
    );
  }

  protected register(event: Event): void {
    event.preventDefault();
    if (!this.canSubmit()) {
      return;
    }
    submit(this.reservationForm, async () => {
      const { idClient, bookIds } = this.formModel();
      this.saving.set(true);
      this.serverError.set('');
      try {
        await firstValueFrom(
          this.reservationService.save({ idClient: idClient!, details: bookIds.map((idBook) => ({ idBook })) }),
        );
        this.flash.set('Reserva registrada.');
        await this.router.navigate(['/reservations']);
      } catch (error) {
        await this.handleError(error);
      } finally {
        this.saving.set(false);
      }
    });
  }

  private async handleError(error: unknown): Promise<void> {
    const message = errorMessage(error);
    if (!(error instanceof HttpErrorResponse)) {
      this.serverError.set(message);
      return;
    }
    if (error.status === 404 && message.startsWith('ID CLIENT NOT FOUND')) {
      this.clientStore.reload();
      this.setClient(null);
      this.serverError.set('El cliente seleccionado ya no existe.');
      return;
    }
    if (error.status === 404 && message.startsWith('ID BOOK NOT FOUND')) {
      const id = Number(message.split(':')[1]);
      this.dropBooks([id]);
      this.bookStore.reload();
      this.serverError.set('El libro seleccionado ya no existe.');
      return;
    }
    if (error.status === 409 && message.includes('no está disponible')) {
      await this.dropUnavailable(message);
      return;
    }
    // 400 u otro 409: no deberían ocurrir desde esta pantalla
    this.serverError.set(message);
  }

  /** Otro usuario tomó algún libro: se relee la lista y se quitan los que ya no están disponibles. */
  private async dropUnavailable(fallback: string): Promise<void> {
    try {
      const fresh = await firstValueFrom(this.bookService.findAll());
      const unavailable = fresh.filter((b) => !b.available && this.selectedIds().includes(b.idBook!));
      this.bookStore.reload();
      if (!unavailable.length) {
        this.serverError.set(fallback);
        return;
      }
      this.dropBooks(unavailable.map((b) => b.idBook!));
      const titles = unavailable.map((b) => `«${b.title}»`).join(', ');
      this.serverError.set(`Estos libros ya no están disponibles: ${titles}. Se quitaron de la selección.`);
    } catch {
      this.bookStore.reload();
      this.serverError.set(fallback);
    }
  }

  private dropBooks(ids: number[]): void {
    this.formModel.update((m) => ({ ...m, bookIds: m.bookIds.filter((x) => !ids.includes(x)) }));
  }
}
