package com.mitocode.service.impl;

import com.mitocode.exception.ConflictException;
import com.mitocode.exception.ModelNotFoundException;
import com.mitocode.model.Book;
import com.mitocode.model.Client;
import com.mitocode.model.Reservation;
import com.mitocode.model.ReservationDetail;
import com.mitocode.repo.IBookRepo;
import com.mitocode.repo.IClientRepo;
import com.mitocode.repo.IGenericRepo;
import com.mitocode.repo.IReservationDetailRepo;
import com.mitocode.repo.IReservationRepo;
import com.mitocode.service.IReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl extends CRUDImpl<Reservation, Integer> implements IReservationService {

    private final IReservationRepo repo;
    private final IReservationDetailRepo detailRepo;
    private final IClientRepo clientRepo;
    private final IBookRepo bookRepo;
    private final MessageSource messageSource;

    @Override
    protected IGenericRepo<Reservation, Integer> getRepo() {
        return repo;
    }

    // Maestro-detalle: la reserva y sus lineas se guardan en la misma transaccion (cascade ALL).
    // rollbackFor: los metodos declaran Exception; cualquier error deshace los libros ya marcados como no disponibles.
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Reservation save(Reservation reservation) throws Exception {
        reservation.setIdReservation(null);
        if (reservation.getReservationDate() == null) {
            reservation.setReservationDate(LocalDateTime.now());
        }
        this.prepare(reservation);
        return super.save(reservation);
    }

    // Edicion: se liberan los libros y lineas actuales y se reemplazan por los recibidos
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Reservation update(Integer id, Reservation reservation) throws Exception {
        Reservation current = this.findById(id); // 404 si no existe
        if (reservation.getReservationDate() == null) {
            reservation.setReservationDate(current.getReservationDate());
        }
        // Se leen antes de liberar: los UPDATE con clearAutomatically desacoplan "current"
        List<Integer> currentBooks = bookIds(current);
        this.releaseBooks(currentBooks); // conservar el mismo libro en la edicion sigue siendo posible
        detailRepo.deleteByReservationId(id);
        this.prepare(reservation);
        return super.update(id, reservation);
    }

    // Borrado: los libros de la reserva vuelven a estar disponibles
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void delete(Integer id) throws Exception {
        Reservation current = this.findById(id); // 404 si no existe
        this.releaseBooks(bookIds(current));
        super.delete(id);
    }

    @Override
    public List<Reservation> findByClient(Integer idClient) throws Exception {
        // Un cliente inexistente es 404; uno sin reservas devuelve una lista vacia
        if (!clientRepo.existsById(idClient)) {
            throw new ModelNotFoundException("ID CLIENT NOT FOUND: " + idClient);
        }
        return repo.findByClientIdClientOrderByReservationDateDescIdReservationDesc(idClient);
    }

    // Valida cliente y libros, reserva los libros y enlaza cada detalle con su reserva (back-reference del mappedBy)
    private void prepare(Reservation reservation) {
        if (reservation.getDetails() == null || reservation.getDetails().isEmpty()) {
            throw new ConflictException("La reserva debe tener al menos un libro");
        }

        Integer idClient = reservation.getClient() == null ? null : reservation.getClient().getIdClient();
        if (idClient == null || !clientRepo.existsById(idClient)) {
            throw new ModelNotFoundException("ID CLIENT NOT FOUND: " + idClient);
        }

        Set<Integer> idBooks = new LinkedHashSet<>();
        for (ReservationDetail detail : reservation.getDetails()) {
            Integer idBook = detail.getBook() == null ? null : detail.getBook().getIdBook();
            if (idBook == null || !bookRepo.existsById(idBook)) {
                throw new ModelNotFoundException("ID BOOK NOT FOUND: " + idBook);
            }
            // uk_reservation_detail_reservation_book: un libro una sola vez por reserva
            if (!idBooks.add(idBook)) {
                throw new ConflictException("El libro " + idBook + " está repetido en la reserva");
            }
        }

        // UPDATE condicional atomico: 0 filas = el libro ya esta reservado (409).
        // Si falla, el rollback de la transaccion devuelve los libros tomados antes en esta peticion.
        for (Integer idBook : idBooks) {
            if (bookRepo.reserveIfAvailable(idBook) == 0) {
                throw new ConflictException(messageSource.getMessage(
                        "reservation.book.notAvailable", new Object[]{String.valueOf(idBook)}, LocaleContextHolder.getLocale()));
            }
        }

        // Las entidades se cargan despues de los UPDATE (clearAutomatically desacopla lo cargado antes)
        Client client = clientRepo.findById(idClient)
                .orElseThrow(() -> new ModelNotFoundException("ID CLIENT NOT FOUND: " + idClient));
        reservation.setClient(client);

        for (ReservationDetail detail : reservation.getDetails()) {
            Integer idBook = detail.getBook().getIdBook();
            Book book = bookRepo.findById(idBook)
                    .orElseThrow(() -> new ModelNotFoundException("ID BOOK NOT FOUND: " + idBook));
            detail.setIdDetail(null);
            detail.setBook(book);
            detail.setReservation(reservation);
        }
    }

    private List<Integer> bookIds(Reservation reservation) {
        if (reservation.getDetails() == null) {
            return List.of();
        }
        return reservation.getDetails().stream()
                .map(ReservationDetail::getBook)
                .filter(b -> b != null && b.getIdBook() != null)
                .map(Book::getIdBook)
                .distinct()
                .toList();
    }

    private void releaseBooks(List<Integer> ids) {
        if (!ids.isEmpty()) {
            bookRepo.releaseBooks(ids);
        }
    }
}
