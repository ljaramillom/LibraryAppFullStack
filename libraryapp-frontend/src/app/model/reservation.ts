export interface ReservationDetail {
  idDetail?: number;
  idBook: number;
}

export interface Reservation {
  idReservation?: number;
  /** LocalDateTime ISO sin zona, p. ej. "2026-11-28T10:42:00" */
  reservationDate?: string;
  idClient: number;
  details: ReservationDetail[];
}
