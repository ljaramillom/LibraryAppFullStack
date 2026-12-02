package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReservationDetailDTO {

    // Solo lectura: en POST/PUT se ignora, las lineas se crean de nuevo
    private Integer idDetail;

    // reservationMapper lo traslada a detail.book.idBook
    @NotNull(message = "{reservation.detail.idBook.required}")
    private Integer idBook;
}
