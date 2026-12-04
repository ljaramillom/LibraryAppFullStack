package com.mitocode.service.impl;

import com.mitocode.exception.ConflictException;
import com.mitocode.model.Client;
import com.mitocode.repo.IClientRepo;
import com.mitocode.repo.IGenericRepo;
import com.mitocode.repo.IReservationRepo;
import com.mitocode.service.IClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ClientServiceImpl extends CRUDImpl<Client, Integer> implements IClientService {

    private final IClientRepo repo;
    private final IReservationRepo reservationRepo;
    private final MessageSource messageSource;

    @Override
    protected IGenericRepo<Client, Integer> getRepo() {
        return repo;
    }

    @Override
    public Client save(Client client) throws Exception {
        // Un id en el body de un POST no debe convertir el alta en una edicion
        client.setIdClient(null);
        normalize(client);
        if (repo.existsByDniIgnoreCase(client.getDni())) {
            throw conflict("client.dni.duplicate", client.getDni());
        }
        if (repo.existsByEmailIgnoreCase(client.getEmail())) {
            throw conflict("client.email.duplicate", client.getEmail());
        }
        return super.save(client);
    }

    @Override
    public Client update(Integer id, Client client) throws Exception {
        // Primero el 404 si el id no existe; despues el 409 por DNI o email repetido
        this.findById(id);
        normalize(client);
        if (repo.existsByDniIgnoreCaseAndIdClientNot(client.getDni(), id)) {
            throw conflict("client.dni.duplicate", client.getDni());
        }
        if (repo.existsByEmailIgnoreCaseAndIdClientNot(client.getEmail(), id)) {
            throw conflict("client.email.duplicate", client.getEmail());
        }
        return super.update(id, client);
    }

    @Override
    public void delete(Integer id) throws Exception {
        // 404 si no existe; 409 si tiene reservas (la FK sin ON DELETE lo rechazaria con un 500)
        this.findById(id);
        if (reservationRepo.existsByClientIdClient(id)) {
            throw conflict("client.delete.hasReservations", String.valueOf(id));
        }
        super.delete(id);
    }

    // Nombre y apellido sin espacios alrededor; el email ademas siempre en minusculas
    private void normalize(Client client) {
        if (client.getFirstName() != null) {
            client.setFirstName(client.getFirstName().trim());
        }
        if (client.getLastName() != null) {
            client.setLastName(client.getLastName().trim());
        }
        if (client.getEmail() != null) {
            client.setEmail(client.getEmail().trim().toLowerCase(Locale.ROOT));
        }
    }

    // Mensaje 409 traducido con el mismo messages*.properties que la validacion
    private ConflictException conflict(String key, String value) {
        return new ConflictException(
                messageSource.getMessage(key, new Object[]{value}, LocaleContextHolder.getLocale()));
    }
}
