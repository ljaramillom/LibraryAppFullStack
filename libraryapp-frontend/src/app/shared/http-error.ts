import { HttpErrorResponse } from '@angular/common/http';

/** Cuerpo de error del backend (CustomErrorTemplate). */
interface ApiError {
  datetime?: string;
  message?: string;
  details?: string;
}

/** Texto para mostrar al usuario a partir de un error HTTP. */
export function errorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'No se pudo conectar con el servidor.';
    }
    const body = err.error as ApiError | null;
    if (body && typeof body === 'object' && body.message) {
      return body.message;
    }
    return `Error ${err.status} al comunicarse con el servidor.`;
  }
  return 'Ocurrió un error inesperado.';
}
