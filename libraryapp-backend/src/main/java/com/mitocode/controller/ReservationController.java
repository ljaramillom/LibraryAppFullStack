package com.mitocode.controller;

import com.mitocode.dto.ReservationDTO;
import com.mitocode.model.Reservation;
import com.mitocode.service.IReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("v1/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final IReservationService service;
    @Qualifier("reservationMapper")
    private final ModelMapper reservationMapper;

    @GetMapping
    public ResponseEntity<List<ReservationDTO>> findAll() throws Exception {
        List<ReservationDTO> list = service.findAll().stream().map(this::convertToDto).toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservationDTO> findById(@PathVariable Integer id) throws Exception {
        Reservation reservation = service.findById(id);

        return ResponseEntity.ok(this.convertToDto(reservation));
    }

    // Reservas de un cliente, de la mas reciente a la mas antigua; 404 si el cliente no existe
    @GetMapping("/client/{idClient}")
    public ResponseEntity<List<ReservationDTO>> findByClient(@PathVariable Integer idClient) throws Exception {
        List<ReservationDTO> list = service.findByClient(idClient).stream().map(this::convertToDto).toList();

        return ResponseEntity.ok(list);
    }

    @PostMapping
    public ResponseEntity<Void> save(@Valid @RequestBody ReservationDTO dto) throws Exception {
        Reservation obj = service.save(this.convertToEntity(dto));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(obj.getIdReservation()).toUri();

        return ResponseEntity.created(location).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReservationDTO> update(@PathVariable Integer id, @Valid @RequestBody ReservationDTO dto) throws Exception {
        Reservation obj = service.update(id, this.convertToEntity(dto));

        return ResponseEntity.ok(this.convertToDto(obj));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) throws Exception {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private Reservation convertToEntity(ReservationDTO dto) {
        return reservationMapper.map(dto, Reservation.class);
    }

    private ReservationDTO convertToDto(Reservation obj) {
        return reservationMapper.map(obj, ReservationDTO.class);
    }
}
