package com.mitocode.service.impl;

import com.mitocode.config.MessageConfig;
import com.mitocode.exception.ModelNotFoundException;
import com.mitocode.model.Reservation;
import com.mitocode.repo.IBookRepo;
import com.mitocode.repo.IClientRepo;
import com.mitocode.repo.IReservationDetailRepo;
import com.mitocode.repo.IReservationRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private IReservationRepo repo;
    @Mock
    private IReservationDetailRepo detailRepo;
    @Mock
    private IClientRepo clientRepo;
    @Mock
    private IBookRepo bookRepo;

    private ReservationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReservationServiceImpl(repo, detailRepo, clientRepo, bookRepo, new MessageConfig().messageSource());
    }

    @Test
    void findByClientReturnsRepoListNewestFirst() throws Exception {
        List<Reservation> list = List.of(new Reservation(), new Reservation());
        when(clientRepo.existsById(3)).thenReturn(true);
        when(repo.findByClientIdClientOrderByReservationDateDescIdReservationDesc(3)).thenReturn(list);

        assertThat(service.findByClient(3)).isSameAs(list);
    }

    @Test
    void findByClientUnknownClientThrows404() {
        when(clientRepo.existsById(99)).thenReturn(false);

        assertThatThrownBy(() -> service.findByClient(99))
                .isInstanceOf(ModelNotFoundException.class)
                .hasMessage("ID CLIENT NOT FOUND: 99");
        verify(repo, never()).findByClientIdClientOrderByReservationDateDescIdReservationDesc(anyInt());
    }
}
