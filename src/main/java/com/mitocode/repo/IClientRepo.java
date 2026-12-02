package com.mitocode.repo;

import com.mitocode.model.Client;

public interface IClientRepo extends IGenericRepo<Client, Integer> {

    // Alta: ¿ya existe un cliente con ese DNI / email?
    boolean existsByDniIgnoreCase(String dni);
    boolean existsByEmailIgnoreCase(String email);

    // Edicion: ¿otro cliente (distinto del que se edita) ya usa ese DNI / email?
    boolean existsByDniIgnoreCaseAndIdClientNot(String dni, Integer idClient);
    boolean existsByEmailIgnoreCaseAndIdClientNot(String email, Integer idClient);
}
