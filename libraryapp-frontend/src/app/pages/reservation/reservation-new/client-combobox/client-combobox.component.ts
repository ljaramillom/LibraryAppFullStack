import { Component, computed, ElementRef, input, model, signal, viewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Client } from '../../../../model/client';
import { normalizeText } from '../../../../shared/text';

const MAX_OPTIONS = 8;

let nextId = 0;

/**
 * Selector de cliente con el patrón combobox de ARIA 1.2 (lista emergente, aria-activedescendant).
 * Escribir filtra por nombre o DNI; flechas mueven, Enter elige, Escape cierra.
 */
@Component({
  selector: 'app-client-combobox',
  imports: [RouterLink],
  templateUrl: './client-combobox.component.html',
  styleUrl: './client-combobox.component.css',
})
export class ClientComboboxComponent {
  readonly clients = input.required<Client[]>();
  /** true mientras los clientes cargan: no se muestra "No hay clientes registrados". */
  readonly loading = input(false);
  /** idClient elegido, o null. */
  readonly value = model<number | null>(null);

  protected readonly inputId = `client-combobox-${nextId++}`;
  protected readonly listId = `${this.inputId}-list`;

  private readonly inputRef = viewChild<ElementRef<HTMLInputElement>>('input');

  protected readonly text = signal('');
  protected readonly open = signal(false);
  protected readonly activeIndex = signal(-1);

  protected readonly selected = computed(() => this.clients().find((c) => c.idClient === this.value()) ?? null);

  protected readonly matches = computed(() => {
    const term = normalizeText(this.text());
    const list = this.clients()
      .filter((c) => !term || normalizeText(`${c.firstName} ${c.lastName} ${c.dni}`).includes(term))
      .sort((a, b) => this.fullName(a).localeCompare(this.fullName(b), 'es'));
    return list.slice(0, MAX_OPTIONS);
  });

  protected readonly activeId = computed(() =>
    this.open() && this.activeIndex() >= 0 ? this.optionId(this.matches()[this.activeIndex()]) : null,
  );

  protected fullName(client: Client): string {
    return `${client.firstName} ${client.lastName}`;
  }

  protected label(client: Client): string {
    return `${this.fullName(client)} · ${client.dni}`;
  }

  protected optionId(client: Client | undefined): string | null {
    return client ? `${this.listId}-${client.idClient}` : null;
  }

  /** Muestra el cliente elegido en el campo (también si se elige desde fuera). */
  protected displayText(): string {
    const selected = this.selected();
    return selected && !this.open() ? this.label(selected) : this.text();
  }

  protected onInput(event: Event): void {
    this.text.set((event.target as HTMLInputElement).value);
    // Escribir de nuevo descarta la elección anterior
    if (this.value() !== null) {
      this.value.set(null);
    }
    this.open.set(true);
    this.activeIndex.set(this.matches().length ? 0 : -1);
  }

  protected onKeydown(event: KeyboardEvent): void {
    const count = this.matches().length;
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        if (!this.open()) {
          this.openList();
        } else if (count) {
          this.activeIndex.set((this.activeIndex() + 1) % count);
        }
        break;
      case 'ArrowUp':
        event.preventDefault();
        if (!this.open()) {
          this.openList();
        } else if (count) {
          this.activeIndex.set((this.activeIndex() - 1 + count) % count);
        }
        break;
      case 'Enter':
        // No enviar el formulario mientras la lista está abierta
        if (this.open()) {
          event.preventDefault();
          const option = this.matches()[this.activeIndex()];
          if (option) {
            this.choose(option);
          }
        }
        break;
      case 'Escape':
        if (this.open()) {
          event.preventDefault();
          event.stopPropagation();
          this.close();
        }
        break;
    }
  }

  // mousedown con preventDefault: el campo no pierde el foco antes de elegir
  protected onOptionMousedown(event: MouseEvent, client: Client): void {
    event.preventDefault();
    this.choose(client);
  }

  protected onBlur(): void {
    this.close();
  }

  protected clear(): void {
    this.value.set(null);
    this.text.set('');
    this.inputRef()?.nativeElement.focus();
  }

  private openList(): void {
    if (this.selected()) {
      // Con un cliente elegido, la lista parte de su nombre
      this.text.set('');
    }
    this.open.set(true);
    this.activeIndex.set(this.matches().length ? 0 : -1);
  }

  private choose(client: Client): void {
    this.value.set(client.idClient!);
    this.text.set(this.label(client));
    this.close();
  }

  private close(): void {
    this.open.set(false);
    this.activeIndex.set(-1);
  }
}
