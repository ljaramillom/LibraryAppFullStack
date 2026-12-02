package com.mitocode.repo;

import com.mitocode.model.Book;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface IBookRepo extends IGenericRepo<Book, Integer> {

    // Alta: ¿ya existe un libro con ese ISBN?
    boolean existsByIsbnIgnoreCase(String isbn);

    // Edicion: ¿otro libro (distinto del que se edita) ya usa ese ISBN?
    boolean existsByIsbnIgnoreCaseAndIdBookNot(String isbn, Integer idBook);

    // ¿La categoria tiene libros? (impide borrarla: la FK fk_book_category lo rechazaria)
    boolean existsByCategoryIdCategory(Integer idCategory);

    // Reserva atomica: marca el libro como no disponible solo si lo estaba.
    // Devuelve 0 si el libro no existe o ya estaba reservado (dos reservas simultaneas no pueden tomarlo a la vez).
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Book b SET b.available = false WHERE b.idBook = :id AND b.available = true")
    int reserveIfAvailable(@Param("id") Integer id);

    // Libera los libros de una reserva que se edita o se elimina
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Book b SET b.available = true WHERE b.idBook IN :ids")
    int releaseBooks(@Param("ids") Collection<Integer> ids);
}
