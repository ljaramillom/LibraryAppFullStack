import { Component, ElementRef, input, output, viewChild } from '@angular/core';

let nextId = 0;

/**
 * Marco de los diálogos de alta/edición (propuesta A, board Libros): <dialog> nativo modal,
 * título + pista, botón "Cerrar". El formulario va proyectado. Escape, "Cerrar" y el clic en
 * el fondo lo cierran; el padre recibe closed() y decide qué pasó.
 */
@Component({
  selector: 'app-form-dialog',
  template: `
    <dialog
      #dialog
      class="dlg"
      [class.wide]="wide()"
      [attr.aria-labelledby]="titleId"
      (close)="closed.emit()"
      (click)="onBackdropClick($event)"
    >
      <div class="dlg-body frame">
        <div class="head">
          <div class="heading">
            <h2 [id]="titleId">{{ title() }}</h2>
            @if (hint()) {
              <span class="hint">{{ hint() }}</span>
            }
          </div>
          <button type="button" class="ib" aria-label="Cerrar" (click)="close()">
            <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M6 6l12 12M18 6 6 18"></path></svg>
          </button>
        </div>
        <ng-content />
      </div>
    </dialog>
  `,
  styles: `
    dialog.wide { width: min(520px, calc(100% - 32px)); }
    .frame { display: flex; flex-direction: column; gap: 20px; }
    .head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; }
    .heading { display: flex; flex-direction: column; gap: 4px; }
    h2 { margin: 0; font-size: 20px; font-weight: 700; }
    .hint { font-size: 13px; color: var(--muted); }
  `,
})
export class FormDialogComponent {
  readonly title = input.required<string>();
  readonly hint = input('Los campos marcados con * son obligatorios.');
  /** 520 px (Libros) en lugar de los 440 px por defecto. */
  readonly wide = input(false);
  readonly closed = output<void>();

  protected readonly titleId = `form-dialog-title-${nextId++}`;

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  open(): void {
    this.dialog().nativeElement.showModal();
  }

  close(): void {
    this.dialog().nativeElement.close();
  }

  // Un clic en el fondo llega al propio <dialog>; el padding está en .dlg-body
  protected onBackdropClick(event: MouseEvent): void {
    if (event.target === this.dialog().nativeElement) {
      this.close();
    }
  }
}
