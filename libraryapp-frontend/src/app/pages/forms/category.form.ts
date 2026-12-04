import { WritableSignal } from '@angular/core';
import { form, validate } from '@angular/forms/signals';

export interface CategoryFormModel {
  nameCategory: string;
  descriptionCategory: string;
  enabledCategory: boolean;
}

export const emptyCategoryForm = (): CategoryFormModel => ({
  nameCategory: '',
  descriptionCategory: '',
  enabledCategory: true,
});

// Mismos limites y textos que CategoryDTO / messages.properties; se valida el texto sin espacios alrededor
function lengthRule(value: string, min: number, max: number, required: string, size: string) {
  const length = value.trim().length;
  if (length === 0) {
    return { kind: 'required', message: required };
  }
  if (length < min || length > max) {
    return { kind: 'size', message: size };
  }
  return undefined;
}

/** Crea el Signal Form de categoría. Debe llamarse en un contexto de inyección. */
export function createCategoryForm(model: WritableSignal<CategoryFormModel>) {
  return form(model, (path) => {
    validate(path.nameCategory, ({ value }) =>
      lengthRule(value(), 3, 50, 'El nombre es obligatorio.', 'El nombre debe tener entre 3 y 50 caracteres.'),
    );
    validate(path.descriptionCategory, ({ value }) =>
      lengthRule(
        value(),
        15,
        150,
        'La descripción es obligatoria.',
        'La descripción debe tener entre 15 y 150 caracteres.',
      ),
    );
  });
}
