import { Component, computed, input, model } from '@angular/core';

/** Pie de tabla de la propuesta A: resumen "Mostrando a–b de n", filas por página (opcional) y botones de página. */
@Component({
  selector: 'app-pager',
  template: `
    <span>{{ summary() }}</span>
    <span class="pages">
      @if (pageSizeOptions().length) {
        <label class="size">
          Filas por página
          <select class="inp" [value]="pageSize()" (change)="onPageSize($event)">
            @for (size of pageSizeOptions(); track size) {
              <option [value]="size">{{ size }}</option>
            }
          </select>
        </label>
      }
      <button type="button" class="ib" aria-label="Página anterior" [disabled]="page() <= 1" (click)="page.set(page() - 1)">
        <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="m15 6-6 6 6 6"></path></svg>
      </button>
      <span>Página {{ page() }} de {{ pageCount() }}</span>
      <button type="button" class="ib" aria-label="Página siguiente" [disabled]="page() >= pageCount()" (click)="page.set(page() + 1)">
        <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="m9 6 6 6-6 6"></path></svg>
      </button>
    </span>
  `,
  styles: `
    :host {
      display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px;
      padding: 12px 16px; border-top: 1px solid var(--border-row); font-size: 13px; color: var(--muted);
    }
    .pages { display: inline-flex; flex-wrap: wrap; align-items: center; gap: 8px; }
    .size { display: inline-flex; align-items: center; gap: 8px; }
    .size .inp { width: 72px; height: 36px; padding: 0 8px; }
  `,
})
export class PagerComponent {
  /** Página actual, empezando en 1. */
  readonly page = model.required<number>();
  readonly pageSize = model.required<number>();
  /** Opciones de "Filas por página"; vacío = sin selector. */
  readonly pageSizeOptions = input<number[]>([]);
  readonly total = input.required<number>();
  /** Sustantivo en plural para el resumen, p. ej. "clientes". */
  readonly noun = input.required<string>();

  protected onPageSize(event: Event): void {
    this.pageSize.set(Number((event.target as HTMLSelectElement).value));
    this.page.set(1);
  }

  protected readonly pageCount = computed(() => Math.max(1, Math.ceil(this.total() / this.pageSize())));
  protected readonly summary = computed(() => {
    const total = this.total();
    if (total === 0) {
      return `0 ${this.noun()}`;
    }
    const from = (this.page() - 1) * this.pageSize() + 1;
    const to = Math.min(total, this.page() * this.pageSize());
    return `Mostrando ${from}–${to} de ${total} ${this.noun()}`;
  });
}
