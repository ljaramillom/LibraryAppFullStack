package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReservationDTO {

    private Integer idReservation;

    // Opcional: si llega vacia, el servicio usa la fecha y hora actual (en PUT conserva la existente)
    private LocalDateTime reservationDate;

    // reservationMapper lo traslada a reservation.client.idClient
    @NotNull(message = "{reservation.idClient.required}")
    private Integer idClient;

    // Una reserva tiene al menos un libro
    @NotEmpty(message = "{reservation.details.required}")
    private List<@Valid ReservationDetailDTO> details;
}
