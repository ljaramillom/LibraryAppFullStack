import { WritableSignal } from '@angular/core';
import { form, validate } from '@angular/forms/signals';

export interface ReservationFormModel {
  idClient: number | null;
  /** Libros elegidos, en el orden de selección. */
  bookIds: number[];
}

export const emptyReservationForm = (): ReservationFormModel => ({ idClient: null, bookIds: [] });

/** Signal Form de la reserva (textos de messages.properties). Debe llamarse en un contexto de inyección. */
export function createReservationForm(model: WritableSignal<ReservationFormModel>) {
  return form(model, (path) => {
    validate(path.idClient, ({ value }) =>
      value() === null ? { kind: 'required', message: 'El cliente es obligatorio' } : undefined,
    );
    validate(path.bookIds, ({ value }) =>
      value().length ? undefined : { kind: 'required', message: 'La reserva debe tener al menos un libro' },
    );
  });
}
