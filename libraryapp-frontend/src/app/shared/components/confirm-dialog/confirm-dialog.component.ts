import { Component, ElementRef, input, output, viewChild } from '@angular/core';

let nextId = 0;

/** Confirmación modal con <dialog> nativo. El padre llama a open() y recibe closed(true|false). */
@Component({
  selector: 'app-confirm-dialog',
  template: `
    <dialog
      #dialog
      class="dlg"
      [attr.aria-labelledby]="titleId"
      [attr.aria-describedby]="messageId"
      (close)="onClose()"
    >
      <h2 class="dlg-title" [id]="titleId">{{ title() }}</h2>
      <p class="dlg-message" [id]="messageId">{{ message() }}</p>
      <div class="dlg-actions">
        <button #cancelButton type="button" class="btn btn-g" (click)="dialog.close('cancel')">
          {{ cancelLabel() }}
        </button>
        <button type="button" class="btn btn-p" (click)="dialog.close('confirm')">
          {{ confirmLabel() }}
        </button>
      </div>
    </dialog>
  `,
  styles: `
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
}
