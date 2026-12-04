import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Book } from '../../../model/book';
import { Client } from '../../../model/client';
import { Reservation } from '../../../model/reservation';
import { PagerComponent } from '../../../shared/components/pager/pager.component';
import { FlashStatus } from '../../../shared/flash-status';
import { errorMessage } from '../../../shared/http-error';
import { normalizeText } from '../../../shared/text';
import { BookStore } from '../../../store/book.store';
import { ClientStore } from '../../../store/client.store';
import { ReservationStore } from '../../../store/reservation.store';

const PAGE_SIZE = 10;

/**
 * reservationDate llega como LocalDateTime sin zona ("2026-12-02T11:16:35.27"): se lee como hora local,
 * por partes, sin añadir "Z".
 */
function parseLocal(value: string | undefined): Date | null {
  const match = value?.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/);
  if (!match) {
    return null;
  }
  const [, y, mo, d, h, mi] = match.map(Number);
  return new Date(y, mo - 1, d, h, mi);
}

@Component({
  selector: 'app-reservation-list',
  imports: [DatePipe, PagerComponent, RouterLink],
  // Instancias por pantalla: cada visita vuelve a cargar reservas, clientes y libros
  providers: [ReservationStore, ClientStore, BookStore],
  templateUrl: './reservation-list.component.html',
  styleUrl: './reservation-list.component.css',
})
export class ReservationListComponent {
  private readonly reservationStore = inject(ReservationStore);
  private readonly clientStore = inject(ClientStore);
  private readonly bookStore = inject(BookStore);

  protected readonly pageSize = PAGE_SIZE;
  protected readonly clientTerm = signal('');
  protected readonly from = signal('');
  protected readonly to = signal('');
  protected readonly page = signal(1);
  /** Reservas abiertas, por idReservation: sobreviven a la paginación y los filtros. */
  protected readonly expanded = signal<ReadonlySet<number>>(new Set());
  /** "Reserva registrada." al volver de Nueva reserva. */
  protected readonly status = signal(inject(FlashStatus).take());

  // value() lanza si el recurso está en error: se lee solo cuando hay valor
  private readonly reservations = computed<Reservation[]>(() => {
    const resource = this.reservationStore.reservationsResource;
    const list = resource.hasValue() ? resource.value() : [];
    // ISO sin zona: el orden de texto es el orden de fecha
    return [...list].sort(
      (a, b) =>
        (b.reservationDate ?? '').localeCompare(a.reservationDate ?? '') || b.idReservation! - a.idReservation!,
    );
  });

  private readonly clientById = computed(() => {
    const resource = this.clientStore.clientsResource;
    const list = resource.hasValue() ? resource.value() : [];
    return new Map<number, Client>(list.map((c) => [c.idClient!, c]));
  });

  private readonly bookById = computed(() => {
    const resource = this.bookStore.booksResource;
    const list = resource.hasValue() ? resource.value() : [];
    return new Map<number, Book>(list.map((b) => [b.idBook!, b]));
  });

  protected readonly rangeError = computed(() =>
    this.from() && this.to() && this.from() > this.to() ? 'La fecha «Desde» no puede ser posterior a «Hasta».' : '',
  );

  protected readonly filtered = computed(() => {
    if (this.rangeError()) {
      return [];
    }
    const term = normalizeText(this.clientTerm());
    const from = this.from();
    const to = this.to();
    return this.reservations().filter((r) => {
      // Día local = los 10 primeros caracteres; ambos extremos incluidos
      const day = (r.reservationDate ?? '').slice(0, 10);
      if ((from && day < from) || (to && day > to)) {
        return false;
      }
      if (!term) {
        return true;
      }
      const client = this.clientById().get(r.idClient);
      return !!client && normalizeText(`${client.firstName} ${client.lastName} ${client.dni}`).includes(term);
    });
  });

  protected readonly rows = computed(() => {
    const start = (this.page() - 1) * PAGE_SIZE;
    return this.filtered().slice(start, start + PAGE_SIZE);
  });

  protected readonly loadingFirstTime = computed(
    () => this.reservationStore.$loading() && this.reservations().length === 0,
  );
  protected readonly loadError = computed(() => {
    const error = this.reservationStore.$error();
    return error ? errorMessage(error) : '';
  });
  protected readonly hasReservations = computed(() => this.reservations().length > 0);

  constructor() {
    effect(() => {
      const pages = Math.max(1, Math.ceil(this.filtered().length / PAGE_SIZE));
      if (this.page() > pages) {
        this.page.set(pages);
      }
    });
  }

  protected date(r: Reservation): Date | null {
    return parseLocal(r.reservationDate);
  }

  protected clientName(r: Reservation): string | null {
    const client = this.clientById().get(r.idClient);
    return client ? `${client.firstName} ${client.lastName}` : null;
  }

  protected book(idBook: number): Book | undefined {
    return this.bookById().get(idBook);
  }

  protected bookCount(r: Reservation): string {
    const n = r.details.length;
    return n === 1 ? '1 libro' : `${n} libros`;
  }

  protected isOpen(r: Reservation): boolean {
    return this.expanded().has(r.idReservation!);
  }

  protected toggle(r: Reservation): void {
    const next = new Set(this.expanded());
    if (!next.delete(r.idReservation!)) {
      next.add(r.idReservation!);
    }
    this.expanded.set(next);
  }

  protected onClientTerm(event: Event): void {
    this.clientTerm.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }

  protected onFrom(event: Event): void {
    this.from.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }

  protected onTo(event: Event): void {
    this.to.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }

  protected retry(): void {
    this.reservationStore.reload();
    this.clientStore.reload();
    this.bookStore.reload();
  }
}
