package com.mitocode.controller;

import com.mitocode.config.MapperConfig;
import com.mitocode.config.MessageConfig;
import com.mitocode.exception.ModelNotFoundException;
import com.mitocode.model.Book;
import com.mitocode.model.Client;
import com.mitocode.model.Reservation;
import com.mitocode.model.ReservationDetail;
import com.mitocode.service.IReservationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import({MapperConfig.class, MessageConfig.class})
class ReservationControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private IReservationService service;

    private static Reservation reservation() {
        Reservation reservation = new Reservation(5, LocalDateTime.of(2026, 12, 2, 11, 16, 35),
                new Client(3, "Ana", "Perez", "12345678", "ana@mail.com"), null);
        reservation.setDetails(List.of(new ReservationDetail(8, reservation,
                new Book(7, "Cien años de soledad", "Gabriel García Márquez", "978-0307474728", false, null))));
        return reservation;
    }

    @Test
    void findAllShowsDateClientAndBooks() throws Exception {
        when(service.findAll()).thenReturn(List.of(reservation()));

        mvc.perform(get("/v1/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservationDate").value("2026-12-02T11:16:35"))
                .andExpect(jsonPath("$[0].idClient").value(3))
                .andExpect(jsonPath("$[0].clientFirstName").value("Ana"))
                .andExpect(jsonPath("$[0].clientLastName").value("Perez"))
                .andExpect(jsonPath("$[0].clientDni").value("12345678"))
                .andExpect(jsonPath("$[0].details[0].idBook").value(7))
                .andExpect(jsonPath("$[0].details[0].title").value("Cien años de soledad"))
                .andExpect(jsonPath("$[0].details[0].author").value("Gabriel García Márquez"))
                .andExpect(jsonPath("$[0].details[0].isbn").value("978-0307474728"));
    }

    @Test
    void findByClientReturnsTheirReservations() throws Exception {
        when(service.findByClient(3)).thenReturn(List.of(reservation()));

        mvc.perform(get("/v1/reservations/client/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idReservation").value(5))
                .andExpect(jsonPath("$[0].clientFirstName").value("Ana"))
                .andExpect(jsonPath("$[0].details[0].title").value("Cien años de soledad"));
    }

    @Test
    void findByClientWithoutReservationsReturnsEmptyList() throws Exception {
        when(service.findByClient(4)).thenReturn(List.of());

        mvc.perform(get("/v1/reservations/client/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void findByClientUnknownReturns404() throws Exception {
        when(service.findByClient(99)).thenThrow(new ModelNotFoundException("ID CLIENT NOT FOUND: 99"));

        mvc.perform(get("/v1/reservations/client/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("ID CLIENT NOT FOUND: 99"));
    }

    @Test
    void findByClientNonNumericReturns400() throws Exception {
        mvc.perform(get("/v1/reservations/client/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void createIgnoresReadOnlyFields() throws Exception {
        when(service.save(any(Reservation.class))).thenReturn(reservation());
        String body = """
                {"idClient":3,"clientFirstName":"Otro","details":[{"idBook":7,"title":"Otro título"}]}
                """;

        mvc.perform(post("/v1/reservations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(service).save(captor.capture());
        Reservation sent = captor.getValue();
        assertThat(sent.getClient().getIdClient()).isEqualTo(3);
        assertThat(sent.getClient().getFirstName()).isNull();
        assertThat(sent.getDetails().getFirst().getBook().getIdBook()).isEqualTo(7);
        assertThat(sent.getDetails().getFirst().getBook().getTitle()).isNull();
    }
}
