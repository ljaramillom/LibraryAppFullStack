package com.mitocode.repo;

import com.mitocode.model.ReservationDetail;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IReservationDetailRepo extends IGenericRepo<ReservationDetail, Integer> {

    // Borrado inmediato (no espera al flush) de las lineas de una reserva.
    // Necesario en la edicion: Hibernate ejecuta los INSERT antes que los DELETE y,
    // si se repite un libro, chocaria con uk_reservation_detail_reservation_book.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM ReservationDetail d WHERE d.reservation.idReservation = :idReservation")
    void deleteByReservationId(@Param("idReservation") Integer idReservation);

    // ¿El libro aparece en alguna reserva? (impide borrarlo: la FK fk_reservation_detail_book lo rechazaria)
    boolean existsByBookIdBook(Integer idBook);
}
