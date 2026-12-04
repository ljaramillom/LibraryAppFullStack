package com.mitocode.repo;

import com.mitocode.model.Reservation;

import java.util.List;

public interface IReservationRepo extends IGenericRepo<Reservation, Integer> {

    // ¿El cliente tiene reservas? (impide borrarlo: la FK fk_reservation_client lo rechazaria)
    boolean existsByClientIdClient(Integer idClient);

    // Reservas de un cliente, de la mas reciente a la mas antigua (a igual fecha, la de id mayor primero)
    List<Reservation> findByClientIdClientOrderByReservationDateDescIdReservationDesc(Integer idClient);
}
