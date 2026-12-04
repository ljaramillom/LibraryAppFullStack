package com.mitocode.service.impl;

import com.mitocode.exception.ConflictException;
import com.mitocode.exception.ModelNotFoundException;
import com.mitocode.model.Book;
import com.mitocode.model.Category;
import com.mitocode.repo.IBookRepo;
import com.mitocode.repo.ICategoryRepo;
import com.mitocode.repo.IGenericRepo;
import com.mitocode.repo.IReservationDetailRepo;
import com.mitocode.service.IBookService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BookServiceImpl extends CRUDImpl<Book, Integer> implements IBookService {

    private final IBookRepo repo;
    private final ICategoryRepo categoryRepo;
    private final IReservationDetailRepo reservationDetailRepo;
    private final MessageSource messageSource;

    @Override
    protected IGenericRepo<Book, Integer> getRepo() {
        return repo;
    }

    @Override
    public Book save(Book book) throws Exception {
        // Un id en el body de un POST no debe convertir el alta en una edicion
        book.setIdBook(null);
        normalize(book);
        if (repo.existsByIsbnIgnoreCase(book.getIsbn())) {
            throw conflict("book.isbn.duplicate", book.getIsbn());
        }
        book.setCategory(resolveCategory(book));
        return super.save(book);
    }

    @Override
    public Book update(Integer id, Book book) throws Exception {
        // Primero el 404 si el id no existe; despues el 409 por ISBN repetido y el 404 de la categoria
        this.findById(id);
        normalize(book);
        if (repo.existsByIsbnIgnoreCaseAndIdBookNot(book.getIsbn(), id)) {
            throw conflict("book.isbn.duplicate", book.getIsbn());
        }
        book.setCategory(resolveCategory(book));
        return super.update(id, book);
    }

    @Override
    public void delete(Integer id) throws Exception {
        // 404 si no existe; 409 si aparece en alguna reserva (la FK sin ON DELETE lo rechazaria con un 500)
        this.findById(id);
        if (reservationDetailRepo.existsByBookIdBook(id)) {
            throw conflict("book.delete.hasReservations", String.valueOf(id));
        }
        super.delete(id);
    }

    // La categoria debe existir: 404 en lugar del 500 de la FK fk_book_category
    private Category resolveCategory(Book book) {
        Integer idCategory = book.getCategory() == null ? null : book.getCategory().getIdCategory();
        Category category = (idCategory == null ? null : categoryRepo.findById(idCategory).orElse(null));
        if (category == null) {
            throw new ModelNotFoundException(message("book.category.notFound", String.valueOf(idCategory)));
        }
        return category;
    }

    // Titulo, autor e ISBN se guardan sin espacios alrededor
    private void normalize(Book book) {
        if (book.getTitle() != null) {
            book.setTitle(book.getTitle().trim());
        }
        if (book.getAuthor() != null) {
            book.setAuthor(book.getAuthor().trim());
        }
        if (book.getIsbn() != null) {
            book.setIsbn(book.getIsbn().trim());
        }
    }

    // Mensaje 409 traducido con el mismo messages*.properties que la validacion
    private ConflictException conflict(String key, String value) {
        return new ConflictException(message(key, value));
    }

    private String message(String key, String value) {
        return messageSource.getMessage(key, new Object[]{value}, LocaleContextHolder.getLocale());
    }
}
