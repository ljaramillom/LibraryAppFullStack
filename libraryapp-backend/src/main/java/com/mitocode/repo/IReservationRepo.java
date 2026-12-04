package com.mitocode.repo;

import com.mitocode.model.Reservation;

public interface IReservationRepo extends IGenericRepo<Reservation, Integer> {

    // ¿El cliente tiene reservas? (impide borrarlo: la FK fk_reservation_client lo rechazaria)
    boolean existsByClientIdClient(Integer idClient);
}
