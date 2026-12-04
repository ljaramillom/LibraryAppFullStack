import { WritableSignal } from '@angular/core';
import { form, maxLength, validate } from '@angular/forms/signals';

export interface BookFormModel {
  title: string;
  author: string;
  isbn: string;
  /** Valor del <select>: id de la categoría como texto, '' sin elegir. */
  idCategory: string;
  available: boolean;
}

// Alta: disponible por defecto y sin categoría preseleccionada
export const emptyBookForm = (): BookFormModel => ({ title: '', author: '', isbn: '', idCategory: '', available: true });

// Textos de messages.properties (book.*); se valida el texto sin espacios alrededor
function text(value: string, max: number, required: string, size: string) {
  const v = value.trim();
  if (!v) {
    return { kind: 'required', message: required };
  }
  return v.length > max ? { kind: 'size', message: size } : undefined;
}

/** Crea el Signal Form de libro. Debe llamarse en un contexto de inyección. */
export function createBookForm(model: WritableSignal<BookFormModel>) {
  return form(model, (path) => {
    validate(path.title, ({ value }) =>
      text(value(), 150, 'El título es obligatorio', 'El título no debe superar los 150 caracteres'),
    );
    validate(path.author, ({ value }) =>
      text(value(), 100, 'El autor es obligatorio', 'El autor no debe superar los 100 caracteres'),
    );
    // maxLength también pone maxlength="17" en el input (el formato ISBN no se valida, como en el backend)
    maxLength(path.isbn, 17, { message: 'El ISBN no debe superar los 17 caracteres' });
    validate(path.isbn, ({ value }) =>
      text(value(), 17, 'El ISBN es obligatorio', 'El ISBN no debe superar los 17 caracteres'),
    );
    validate(path.idCategory, ({ value }) =>
      value() ? undefined : { kind: 'required', message: 'La categoría es obligatoria' },
    );
  });
}
