package com.mitocode.controller;

import com.mitocode.config.MapperConfig;
import com.mitocode.config.MessageConfig;
import com.mitocode.exception.ConflictException;
import com.mitocode.exception.ModelNotFoundException;
import com.mitocode.model.Client;
import com.mitocode.service.IClientService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClientController.class)
@Import({MapperConfig.class, MessageConfig.class})
class ClientControllerTest {

    private static final String VALID_BODY = """
            {"firstName":"Ana","lastName":"Perez","dni":"12345678","email":"ana@mail.com"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private IClientService service;

    @Test
    void findAllReturnsDtos() throws Exception {
        when(service.findAll()).thenReturn(List.of(new Client(1, "Ana", "Perez", "12345678", "ana@mail.com")));

        mvc.perform(get("/v1/clients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idClient").value(1))
                .andExpect(jsonPath("$[0].dni").value("12345678"))
                .andExpect(jsonPath("$[0].email").value("ana@mail.com"));
    }

    @Test
    void findByIdNotFoundReturns404() throws Exception {
        when(service.findById(9)).thenThrow(new ModelNotFoundException("ID NOT FOUND: 9"));

        mvc.perform(get("/v1/clients/9")).andExpect(status().isNotFound());
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mvc.perform(get("/v1/clients/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro id tiene un valor no válido"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(service.save(any(Client.class))).thenReturn(new Client(7, "Ana", "Perez", "12345678", "ana@mail.com"));

        mvc.perform(post("/v1/clients").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/v1/clients/7")));
    }

    @Test
    void createWithInvalidDniReturns400WithoutCallingService() throws Exception {
        String body = VALID_BODY.replace("12345678", "1234");

        mvc.perform(post("/v1/clients").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("dni: El DNI debe tener exactamente 8 dígitos numéricos"));
        verify(service, never()).save(any());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/v1/clients").contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El cuerpo de la petición falta o no es un JSON válido"));
    }

    @Test
    void duplicateReturns409() throws Exception {
        when(service.save(any(Client.class))).thenThrow(new ConflictException("Ya existe un cliente con el DNI: 12345678"));

        mvc.perform(post("/v1/clients").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void databaseConstraintViolationReturns409WithoutInternalDetails() throws Exception {
        when(service.save(any(Client.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint uk_client_dni"));

        mvc.perform(post("/v1/clients").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "La operación entra en conflicto con datos existentes (registro duplicado o referenciado)"));
    }

    @Test
    void updateReturns200() throws Exception {
        when(service.update(eq(7), any(Client.class))).thenReturn(new Client(7, "Ana", "Perez", "12345678", "ana@mail.com"));

        mvc.perform(put("/v1/clients/7").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idClient").value(7));
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/v1/clients/7")).andExpect(status().isNoContent());
        verify(service).delete(7);
    }

    @Test
    void deleteWithReservationsReturns409() throws Exception {
        doThrow(new ConflictException("El cliente 7 tiene reservas y no se puede eliminar")).when(service).delete(7);

        mvc.perform(delete("/v1/clients/7")).andExpect(status().isConflict());
    }

    @Test
    void createWithEmailSurroundedBySpacesIsAcceptedAndTrimmed() throws Exception {
        when(service.save(any(Client.class))).thenReturn(new Client(7, "Ana", "Perez", "12345678", "ana@mail.com"));
        String body = VALID_BODY.replace("\"ana@mail.com\"", "\"  Ana@Mail.com \"");

        mvc.perform(post("/v1/clients").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(service).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("Ana@Mail.com");
    }

    @Test
    void unsupportedContentTypeReturns415() throws Exception {
        mvc.perform(post("/v1/clients").contentType(MediaType.TEXT_PLAIN).content(VALID_BODY))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value(
                        "El tipo de contenido de la petición no es válido o no está soportado; use application/json"))
                .andExpect(jsonPath("$.details").value("uri=/v1/clients"));
        verify(service, never()).save(any());
    }

    @Test
    void malformedContentTypeReturns415() throws Exception {
        mvc.perform(post("/v1/clients").contentType("garbage").content(VALID_BODY))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value(
                        "El tipo de contenido de la petición no es válido o no está soportado; use application/json"));
        verify(service, never()).save(any());
    }

    @Test
    void notAcceptableReturns406() throws Exception {
        when(service.findAll()).thenReturn(List.of(new Client(1, "Ana", "Perez", "12345678", "ana@mail.com")));

        mvc.perform(get("/v1/clients").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable());
    }
}
