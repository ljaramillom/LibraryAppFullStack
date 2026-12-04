import { Component, computed, effect, ElementRef, inject, signal, viewChild } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Client } from '../../model/client';
import { ClientService } from '../../services/client.service';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog/confirm-dialog.component';
import { PagerComponent } from '../../shared/components/pager/pager.component';
import { errorMessage } from '../../shared/http-error';
import { normalizeText } from '../../shared/text';
import { ClientStore } from '../../store/client.store';
import { ReservationStore } from '../../store/reservation.store';
import { ClientDialogComponent, ClientDialogResult } from './client-dialog/client-dialog.component';

const PAGE_SIZE = 10;

@Component({
  selector: 'app-client',
  imports: [ClientDialogComponent, ConfirmDialogComponent, PagerComponent],
  // Instancias por pantalla: cada visita vuelve a cargar clientes y reservas
  providers: [ClientStore, ReservationStore],
  templateUrl: './client.component.html',
  styleUrl: './client.component.css',
})
export class ClientComponent {
  private readonly clientService = inject(ClientService);
  private readonly clientStore = inject(ClientStore);
  private readonly reservationStore = inject(ReservationStore);

  private readonly searchInput = viewChild.required<ElementRef<HTMLInputElement>>('searchInput');
  private readonly clientDialog = viewChild.required(ClientDialogComponent);
  private readonly confirmDialog = viewChild.required(ConfirmDialogComponent);

  protected readonly pageSize = PAGE_SIZE;
  protected readonly term = signal('');
  protected readonly page = signal(1);
  protected readonly status = signal('');
  protected readonly pendingDelete = signal<Client | null>(null);
  private opener: HTMLElement | null = null;

  // value() lanza si el recurso está en error: se lee solo cuando hay valor
  private readonly clients = computed(() => {
    const resource = this.clientStore.clientsResource;
    const list = resource.hasValue() ? resource.value() : [];
    return [...list].sort((a, b) => this.fullName(a).localeCompare(this.fullName(b), 'es'));
  });

  protected readonly filtered = computed(() => {
    const term = normalizeText(this.term());
    if (!term) {
      return this.clients();
    }
    return this.clients().filter((c) =>
      [this.fullName(c), c.dni, c.email].some((value) => normalizeText(value).includes(term)),
    );
  });

  protected readonly rows = computed(() => {
    const start = (this.page() - 1) * PAGE_SIZE;
    return this.filtered().slice(start, start + PAGE_SIZE);
  });

  protected readonly loadingFirstTime = computed(() => this.clientStore.$loading() && this.clients().length === 0);
  protected readonly loadError = computed(() => {
    const error = this.clientStore.$error();
    return error ? errorMessage(error) : '';
  });
  protected readonly hasClients = computed(() => this.clients().length > 0);

  /** idClient → número de reservas; null mientras cargan o si fallaron (el borrado queda habilitado). */
  private readonly reservationCounts = computed<Map<number, number> | null>(() => {
    const resource = this.reservationStore.reservationsResource;
    if (this.reservationStore.$loading() || this.reservationStore.$error() || !resource.hasValue()) {
      return null;
    }
    const counts = new Map<number, number>();
    for (const reservation of resource.value()) {
      counts.set(reservation.idClient, (counts.get(reservation.idClient) ?? 0) + 1);
    }
    return counts;
  });

  constructor() {
    // Si un borrado o la búsqueda dejan la página vacía, ir a la última página con filas
    effect(() => {
      const pages = Math.max(1, Math.ceil(this.filtered().length / PAGE_SIZE));
      if (this.page() > pages) {
        this.page.set(pages);
      }
    });
  }

  protected fullName(client: Client): string {
    return `${client.firstName} ${client.lastName}`;
  }

  protected initials(client: Client): string {
    return `${client.firstName.charAt(0)}${client.lastName.charAt(0)}`.toUpperCase();
  }

  protected reservationsOf(client: Client): number {
    return this.reservationCounts()?.get(client.idClient!) ?? 0;
  }

  protected deleteLabel(client: Client): string {
    const count = this.reservationsOf(client);
    const name = this.fullName(client);
    return count
      ? `Eliminar ${name} (tiene ${count} ${count === 1 ? 'reserva' : 'reservas'}; no se puede eliminar)`
      : `Eliminar ${name}`;
  }

  protected onSearch(event: Event): void {
    this.term.set((event.target as HTMLInputElement).value);
    this.page.set(1);
  }

  protected openCreate(event: Event): void {
    this.opener = event.currentTarget as HTMLElement;
    this.clientDialog().open(null);
  }

  protected openEdit(client: Client, event: Event): void {
    this.opener = event.currentTarget as HTMLElement;
    this.clientDialog().open(client);
  }

  protected onClientDialogClosed(result: ClientDialogResult): void {
    switch (result.outcome) {
      case 'created':
        this.status.set('Cliente creado.');
        break;
      case 'updated':
        this.status.set('Cliente actualizado.');
        break;
      case 'missing':
        this.status.set(result.message ?? 'El cliente ya no existe.');
        break;
    }
    if (result.outcome !== 'cancelled') {
      this.clientStore.reload();
    }
    this.restoreFocus();
  }

  protected askDelete(client: Client, event: Event): void {
    this.opener = event.currentTarget as HTMLElement;
    this.pendingDelete.set(client);
    this.confirmDialog().open();
  }

  protected async onDeleteClosed(confirmed: boolean): Promise<void> {
    const client = this.pendingDelete();
    if (!confirmed || !client) {
      this.pendingDelete.set(null);
      this.restoreFocus();
      return;
    }
    try {
      await firstValueFrom(this.clientService.delete(client.idClient!));
      this.status.set('Cliente eliminado.');
      this.clientStore.reload();
      this.opener = null;
    } catch (error) {
      this.status.set(errorMessage(error));
      this.reservationStore.reload();
    } finally {
      this.pendingDelete.set(null);
      this.restoreFocus();
    }
  }

  protected retry(): void {
    this.clientStore.reload();
    this.reservationStore.reload();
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
