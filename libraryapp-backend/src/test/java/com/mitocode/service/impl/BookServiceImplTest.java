package com.mitocode.service.impl;

import com.mitocode.config.MessageConfig;
import com.mitocode.model.Book;
import com.mitocode.model.Category;
import com.mitocode.repo.IBookRepo;
import com.mitocode.repo.ICategoryRepo;
import com.mitocode.repo.IReservationDetailRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

    @Mock
    private IBookRepo repo;
    @Mock
    private ICategoryRepo categoryRepo;
    @Mock
    private IReservationDetailRepo reservationDetailRepo;

    private BookServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BookServiceImpl(repo, categoryRepo, reservationDetailRepo, new MessageConfig().messageSource());
    }

    private static Book book(String title, String author, String isbn) {
        Category category = new Category(2, null, null, null);
        return new Book(null, title, author, isbn, true, category);
    }

    @Test
    void saveTrimsTitleAuthorAndIsbn() throws Exception {
        when(categoryRepo.findById(2)).thenReturn(Optional.of(new Category(2, "Novela", "Novelas de todo tipo y autor", true)));
        when(repo.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book saved = service.save(book("  Rayuela ", " Julio Cortázar  ", " 978-84-376-0494-7 "));

        assertThat(saved.getTitle()).isEqualTo("Rayuela");
        assertThat(saved.getAuthor()).isEqualTo("Julio Cortázar");
        assertThat(saved.getIsbn()).isEqualTo("978-84-376-0494-7");
        verify(repo).existsByIsbnIgnoreCase("978-84-376-0494-7");
    }

    @Test
    void updateTrimsTitleAndAuthor() throws Exception {
        when(repo.findById(4)).thenReturn(Optional.of(book("Rayuela", "Julio Cortázar", "978-84-376-0494-7")));
        when(categoryRepo.findById(2)).thenReturn(Optional.of(new Category(2, "Novela", "Novelas de todo tipo y autor", true)));
        when(repo.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book updated = service.update(4, book(" Rayuela (ed. revisada) ", " Julio Cortázar ", "978-84-376-0494-7"));

        assertThat(updated.getTitle()).isEqualTo("Rayuela (ed. revisada)");
        assertThat(updated.getAuthor()).isEqualTo("Julio Cortázar");
    }
}
