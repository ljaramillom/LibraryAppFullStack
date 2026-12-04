import { Service, signal } from '@angular/core';

/**
 * Mensaje de estado que sobrevive a una navegación (p. ej. "Reserva registrada." al volver al listado).
 * No va en la URL; la pantalla de destino lo toma una sola vez con take().
 */
@Service()
export class FlashStatus {
  private readonly message = signal('');

  set(message: string): void {
    this.message.set(message);
  }

  take(): string {
    const message = this.message();
    this.message.set('');
    return message;
  }
}
