import { WritableSignal } from '@angular/core';
import { form, maxLength, validate } from '@angular/forms/signals';

export interface ClientFormModel {
  firstName: string;
  lastName: string;
  dni: string;
  email: string;
}

export const emptyClientForm = (): ClientFormModel => ({ firstName: '', lastName: '', dni: '', email: '' });

// local@dominio sin espacios: lo mismo que acepta en la práctica @Email del backend
const EMAIL = /^[^\s@]+@[^\s@]+$/;

// Textos de messages.properties (client.*); se valida el texto sin espacios alrededor
function text(value: string, max: number, required: string, size: string) {
  const v = value.trim();
  if (!v) {
    return { kind: 'required', message: required };
  }
  return v.length > max ? { kind: 'size', message: size } : undefined;
}

/** Crea el Signal Form de cliente. Debe llamarse en un contexto de inyección. */
export function createClientForm(model: WritableSignal<ClientFormModel>) {
  return form(model, (path) => {
    validate(path.firstName, ({ value }) =>
      text(value(), 70, 'El nombre es obligatorio', 'El nombre no debe superar los 70 caracteres'),
    );
    validate(path.lastName, ({ value }) =>
      text(value(), 70, 'El apellido es obligatorio', 'El apellido no debe superar los 70 caracteres'),
    );
    // maxLength también pone maxlength="8" en el input
    maxLength(path.dni, 8, { message: 'El DNI debe tener exactamente 8 dígitos numéricos' });
    validate(path.dni, ({ value }) => {
      const v = value().trim();
      if (!v) {
        return { kind: 'required', message: 'El DNI es obligatorio' };
      }
      return /^\d{8}$/.test(v)
        ? undefined
        : { kind: 'format', message: 'El DNI debe tener exactamente 8 dígitos numéricos' };
    });
    validate(path.email, ({ value }) => {
      const v = value().trim();
      if (!v) {
        return { kind: 'required', message: 'El email es obligatorio' };
      }
      if (!EMAIL.test(v)) {
        return { kind: 'format', message: 'El email no tiene un formato válido' };
      }
      return v.length > 100 ? { kind: 'size', message: 'El email no debe superar los 100 caracteres' } : undefined;
    });
  });
}
