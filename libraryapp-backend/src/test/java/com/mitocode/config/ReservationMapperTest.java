package com.mitocode.config;

import com.mitocode.dto.ReservationDTO;
import com.mitocode.dto.ReservationDetailDTO;
import com.mitocode.model.Book;
import com.mitocode.model.Client;
import com.mitocode.model.Reservation;
import com.mitocode.model.ReservationDetail;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReservationMapperTest {

    private final ModelMapper reservationMapper = new MapperConfig().reservationMapper();

    @Test
    void entityToDtoCarriesClientNameAndBookData() {
        Reservation reservation = new Reservation(5, LocalDateTime.of(2026, 12, 2, 11, 16),
                new Client(3, "Ana", "Perez", "12345678", "ana@mail.com"), null);
        reservation.setDetails(List.of(new ReservationDetail(8, reservation,
                new Book(7, "Cien años de soledad", "Gabriel García Márquez", "978-0307474728", false, null))));

        ReservationDTO dto = reservationMapper.map(reservation, ReservationDTO.class);

        assertThat(dto.getIdReservation()).isEqualTo(5);
        assertThat(dto.getIdClient()).isEqualTo(3);
        assertThat(dto.getClientFirstName()).isEqualTo("Ana");
        assertThat(dto.getClientLastName()).isEqualTo("Perez");
        assertThat(dto.getClientDni()).isEqualTo("12345678");
        ReservationDetailDTO detail = dto.getDetails().getFirst();
        assertThat(detail.getIdDetail()).isEqualTo(8);
        assertThat(detail.getIdBook()).isEqualTo(7);
        assertThat(detail.getTitle()).isEqualTo("Cien años de soledad");
        assertThat(detail.getAuthor()).isEqualTo("Gabriel García Márquez");
        assertThat(detail.getIsbn()).isEqualTo("978-0307474728");
    }

    @Test
    void dtoToEntityKeepsOnlyIds() {
        ReservationDetailDTO detail = new ReservationDetailDTO();
        detail.setIdBook(7);
        ReservationDTO dto = new ReservationDTO();
        dto.setIdClient(3);
        dto.setDetails(List.of(detail));

        Reservation reservation = reservationMapper.map(dto, Reservation.class);

        assertThat(reservation.getClient().getIdClient()).isEqualTo(3);
        assertThat(reservation.getDetails().getFirst().getBook().getIdBook()).isEqualTo(7);
        assertThat(reservation.getDetails().getFirst().getReservation()).isNull();
    }
}
