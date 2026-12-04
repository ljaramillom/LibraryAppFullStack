package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    // Solo lectura (GET): datos del libro para listar sin otra consulta. En POST/PUT se ignoran
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String title;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String author;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String isbn;
}
