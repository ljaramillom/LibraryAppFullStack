import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, ElementRef, inject, output, signal, viewChild } from '@angular/core';
import { FormField, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { Client } from '../../../model/client';
import { ClientService } from '../../../services/client.service';
import { errorMessage } from '../../../shared/http-error';
import { createClientForm, emptyClientForm } from '../../forms/client.form';

export interface ClientDialogResult {
  outcome: 'created' | 'updated' | 'cancelled' | 'missing';
  /** Mensaje del servidor cuando el cliente ya no existe (404). */
  message?: string;
}

/** Alta y edición de un cliente en un <dialog> nativo. El padre llama a open(cliente | null). */
@Component({
  selector: 'app-client-dialog',
  imports: [FormField],
  templateUrl: './client-dialog.component.html',
  styleUrl: './client-dialog.component.css',
})
export class ClientDialogComponent {
  private readonly clientService = inject(ClientService);

  readonly closed = output<ClientDialogResult>();

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private readonly firstNameInput = viewChild.required<ElementRef<HTMLInputElement>>('firstNameInput');

  protected readonly formModel = signal(emptyClientForm());
  protected readonly clientForm = createClientForm(this.formModel);
  protected readonly editing = signal<Client | null>(null);
  protected readonly saving = signal(false);
  protected readonly serverError = signal('');
  protected readonly title = computed(() => (this.editing() ? 'Editar cliente' : 'Nuevo cliente'));

  private result: ClientDialogResult = { outcome: 'cancelled' };

  open(client: Client | null): void {
    this.editing.set(client);
    this.serverError.set('');
    this.result = { outcome: 'cancelled' };
    this.formModel.set(
      client
        ? { firstName: client.firstName, lastName: client.lastName, dni: client.dni, email: client.email }
        : emptyClientForm(),
    );
    this.clientForm().reset();
    this.dialog().nativeElement.showModal();
    this.firstNameInput().nativeElement.focus();
  }

  protected save(event: Event): void {
    event.preventDefault();
    if (this.saving()) {
      return;
    }
    submit(this.clientForm, async () => {
      const value = this.formModel();
      const editing = this.editing();
      const body: Client = {
        firstName: value.firstName.trim(),
        lastName: value.lastName.trim(),
        dni: value.dni.trim(),
        email: value.email.trim(),
      };
      this.saving.set(true);
      this.serverError.set('');
      try {
        if (editing) {
          await firstValueFrom(this.clientService.update(editing.idClient!, { ...body, idClient: editing.idClient }));
          this.close({ outcome: 'updated' });
        } else {
          await firstValueFrom(this.clientService.save(body));
          this.close({ outcome: 'created' });
        }
      } catch (error) {
        // 404: el cliente se eliminó en otra parte; 400/409: el diálogo sigue abierto con lo escrito
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.close({ outcome: 'missing', message: errorMessage(error) });
        } else {
          this.serverError.set(errorMessage(error));
        }
      } finally {
        this.saving.set(false);
      }
    });
  }

  protected cancel(): void {
    this.close({ outcome: 'cancelled' });
  }

  // Escape y el clic en el fondo cierran el diálogo con el resultado por defecto (cancelado)
  protected onClose(): void {
    this.closed.emit(this.result);
  }

  protected onBackdropClick(event: MouseEvent): void {
    if (event.target === this.dialog().nativeElement) {
      this.cancel();
    }
  }

  // Solo tras escribir en el campo, como en Categorías
  protected showError(field: { touched(): boolean; dirty(): boolean; invalid(): boolean }): boolean {
    return field.touched() && field.dirty() && field.invalid();
  }

  private close(result: ClientDialogResult): void {
    this.result = result;
    this.dialog().nativeElement.close();
  }
}
