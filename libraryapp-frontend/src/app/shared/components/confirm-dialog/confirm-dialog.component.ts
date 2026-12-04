import { Component, ElementRef, input, output, viewChild } from '@angular/core';

let nextId = 0;

/**
 * Confirmación modal con <dialog> nativo. El padre llama a open() y recibe closed(true|false).
 * variant="danger": icono de papelera, botón rojo y role="alertdialog" (propuesta A, Clientes).
 */
@Component({
  selector: 'app-confirm-dialog',
  template: `
    <dialog
      #dialog
      class="dlg"
      [attr.role]="variant() === 'danger' ? 'alertdialog' : null"
      [attr.aria-labelledby]="titleId"
      [attr.aria-describedby]="messageId"
      (close)="onClose()"
      (click)="onBackdropClick($event)"
    >
      <div class="dlg-body">
      @if (variant() === 'danger') {
        <span class="dlg-icon" aria-hidden="true">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"></path></svg>
        </span>
      }
      <h2 class="dlg-title" [id]="titleId">{{ title() }}</h2>
      <p class="dlg-message" [id]="messageId">{{ message() }}</p>
      <div class="dlg-actions">
        <button #cancelButton type="button" class="btn btn-g" (click)="dialog.close('cancel')">
          {{ cancelLabel() }}
        </button>
        <button
          type="button"
          class="btn"
          [class.btn-p]="variant() === 'primary'"
          [class.btn-d]="variant() === 'danger'"
          (click)="dialog.close('confirm')"
        >
          {{ confirmLabel() }}
        </button>
      </div>
      </div>
    </dialog>
  `,
  styles: `
    .dlg-icon {
      width: 44px; height: 44px; margin-bottom: 16px; border-radius: 12px;
      background: var(--danger-soft); color: var(--danger);
      display: inline-flex; align-items: center; justify-content: center;
    }
    .dlg-title { margin: 0 0 12px; font-size: 20px; font-weight: 700; }
    .dlg-message { margin: 0; font-size: 14px; line-height: 1.55; color: var(--text-2); }
    .dlg-actions { display: flex; justify-content: flex-end; flex-wrap: wrap; gap: 12px; padding-top: 24px; }
  `,
})
export class ConfirmDialogComponent {
  readonly title = input.required<string>();
  readonly message = input.required<string>();
  readonly confirmLabel = input('Aceptar');
  readonly cancelLabel = input('Cancelar');
  readonly variant = input<'primary' | 'danger'>('primary');
  readonly closed = output<boolean>();

  protected readonly titleId = `confirm-title-${nextId}`;
  protected readonly messageId = `confirm-message-${nextId++}`;

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private readonly cancelButton = viewChild.required<ElementRef<HTMLButtonElement>>('cancelButton');

  open(): void {
    const dialog = this.dialog().nativeElement;
    dialog.returnValue = '';
    dialog.showModal();
    this.cancelButton().nativeElement.focus();
  }

  // Escape deja returnValue vacío: cuenta como cancelar
  protected onClose(): void {
    this.closed.emit(this.dialog().nativeElement.returnValue === 'confirm');
  }

  // Un clic en el fondo llega al propio <dialog> (no a su contenido): cancela
  protected onBackdropClick(event: MouseEvent): void {
    const dialog = this.dialog().nativeElement;
    if (event.target === dialog) {
      dialog.close('cancel');
    }
  }
}
