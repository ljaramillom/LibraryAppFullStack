package com.mitocode.config;

import com.mitocode.dto.BookDTO;
import com.mitocode.model.Book;
import com.mitocode.model.Category;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import static org.assertj.core.api.Assertions.assertThat;

class BookMapperTest {

    private final ModelMapper bookMapper = new MapperConfig().bookMapper();

    @Test
    void dtoToEntityPutsIdCategoryIntoCategory() {
        BookDTO dto = new BookDTO(7, "Cien años de soledad", "Gabriel García Márquez", "978-0307474728", true, 3);

        Book book = bookMapper.map(dto, Book.class);

        assertThat(book.getIdBook()).isEqualTo(7);
        assertThat(book.getTitle()).isEqualTo("Cien años de soledad");
        assertThat(book.getAuthor()).isEqualTo("Gabriel García Márquez");
        assertThat(book.getIsbn()).isEqualTo("978-0307474728");
        assertThat(book.getAvailable()).isTrue();
        assertThat(book.getCategory()).isNotNull();
        assertThat(book.getCategory().getIdCategory()).isEqualTo(3);
    }

    @Test
    void entityToDtoReadsIdCategoryFromCategory() {
        Book book = new Book(7, "Cien años de soledad", "Gabriel García Márquez", "978-0307474728", true,
                new Category(3, "Novela", "Novelas de todo tipo y autor", true));

        BookDTO dto = bookMapper.map(book, BookDTO.class);

        assertThat(dto.getIdBook()).isEqualTo(7);
        assertThat(dto.getIdCategory()).isEqualTo(3);
    }
}
