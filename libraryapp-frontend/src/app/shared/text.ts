/** Minúsculas y sin tildes, para buscar sin distinguir mayúsculas ni acentos. */
export function normalizeText(value: string): string {
  return value.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim();
}
