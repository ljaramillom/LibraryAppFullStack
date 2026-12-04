package com.mitocode.service.impl;

import com.mitocode.config.MessageConfig;
import com.mitocode.exception.ConflictException;
import com.mitocode.exception.ModelNotFoundException;
import com.mitocode.model.Client;
import com.mitocode.repo.IClientRepo;
import com.mitocode.repo.IReservationRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    @Mock
    private IClientRepo repo;
    @Mock
    private IReservationRepo reservationRepo;

    private ClientServiceImpl service;

    @BeforeEach
    void setUp() {
        // MessageSource real: tambien comprueba que las claves 409 existen en messages.properties
        service = new ClientServiceImpl(repo, reservationRepo, new MessageConfig().messageSource());
    }

    private static Client client(Integer id, String email) {
        return new Client(id, "Ana", "Perez", "12345678", email);
    }

    @Test
    void saveClearsIdAndLowercasesEmail() throws Exception {
        when(repo.save(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));

        Client saved = service.save(client(99, "  Ana.Perez@Mail.COM "));

        assertThat(saved.getIdClient()).isNull();
        assertThat(saved.getEmail()).isEqualTo("ana.perez@mail.com");
        verify(repo).existsByEmailIgnoreCase("ana.perez@mail.com");
    }

    @Test
    void saveTrimsFirstAndLastName() throws Exception {
        when(repo.save(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));

        Client saved = service.save(new Client(null, " Prueba ", "  QA  ", "12345678", "ana@mail.com"));

        assertThat(saved.getFirstName()).isEqualTo("Prueba");
        assertThat(saved.getLastName()).isEqualTo("QA");
    }

    @Test
    void updateTrimsFirstAndLastName() throws Exception {
        when(repo.findById(5)).thenReturn(Optional.of(client(5, "ana@mail.com")));
        when(repo.save(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));

        Client updated = service.update(5, new Client(null, " Prueba ", " QA ", "12345678", "ana@mail.com"));

        assertThat(updated.getFirstName()).isEqualTo("Prueba");
        assertThat(updated.getLastName()).isEqualTo("QA");
    }

    @Test
    void saveDuplicateDniThrowsTranslatedConflict() {
        when(repo.existsByDniIgnoreCase("12345678")).thenReturn(true);

        assertThatThrownBy(() -> service.save(client(null, "ana@mail.com")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Ya existe un cliente con el DNI: 12345678");
        verify(repo, never()).save(any());
    }

    @Test
    void saveDuplicateEmailThrowsConflict() {
        when(repo.existsByEmailIgnoreCase("ana@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.save(client(null, "ANA@mail.com")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Ya existe un cliente con el email: ana@mail.com");
        verify(repo, never()).save(any());
    }

    @Test
    void updateMissingIdThrowsNotFoundBeforeConflictChecks() {
        when(repo.findById(5)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(5, client(null, "ana@mail.com")))
                .isInstanceOf(ModelNotFoundException.class);
        verify(repo, never()).existsByDniIgnoreCaseAndIdClientNot(anyString(), anyInt());
        verify(repo, never()).save(any());
    }

    @Test
    void updateKeepsOwnDniAndEmailAndSetsIdFromPath() throws Exception {
        when(repo.findById(5)).thenReturn(Optional.of(client(5, "ana@mail.com")));
        when(repo.save(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));

        Client updated = service.update(5, client(77, "Ana@Mail.com"));

        assertThat(updated.getIdClient()).isEqualTo(5);
        assertThat(updated.getEmail()).isEqualTo("ana@mail.com");
        verify(repo).existsByDniIgnoreCaseAndIdClientNot("12345678", 5);
        verify(repo).existsByEmailIgnoreCaseAndIdClientNot("ana@mail.com", 5);
    }

    @Test
    void updateDniUsedByAnotherClientThrowsConflict() {
        when(repo.findById(5)).thenReturn(Optional.of(client(5, "ana@mail.com")));
        when(repo.existsByDniIgnoreCaseAndIdClientNot("12345678", 5)).thenReturn(true);

        assertThatThrownBy(() -> service.update(5, client(null, "ana@mail.com")))
                .isInstanceOf(ConflictException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void deleteClientWithReservationsThrowsConflict() {
        when(repo.findById(5)).thenReturn(Optional.of(client(5, "ana@mail.com")));
        when(reservationRepo.existsByClientIdClient(5)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(5))
                .isInstanceOf(ConflictException.class)
                .hasMessage("El cliente 5 tiene reservas y no se puede eliminar");
        verify(repo, never()).deleteById(any());
    }

    @Test
    void deleteClientWithoutReservations() throws Exception {
        when(repo.findById(5)).thenReturn(Optional.of(client(5, "ana@mail.com")));

        service.delete(5);

        verify(repo).deleteById(5);
    }

    @Test
    void deleteMissingIdThrowsNotFound() {
        when(repo.findById(5)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5)).isInstanceOf(ModelNotFoundException.class);
        verify(repo, never()).deleteById(any());
    }
}
