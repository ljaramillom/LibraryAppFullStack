package com.mitocode.service;

import com.mitocode.model.Reservation;

import java.util.List;

public interface IReservationService extends ICRUD<Reservation, Integer> {

    // Reservas de un cliente; 404 si el cliente no existe
    List<Reservation> findByClient(Integer idClient) throws Exception;
}
