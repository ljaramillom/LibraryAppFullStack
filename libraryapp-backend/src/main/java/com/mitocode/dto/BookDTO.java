package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookDTO {

    private Integer idBook;

    @NotBlank(message = "{book.title.required}")
    @Size(max = 150, message = "{book.title.size}")
    private String title;

    @NotBlank(message = "{book.author.required}")
    @Size(max = 100, message = "{book.author.size}")
    private String author;

    @NotBlank(message = "{book.isbn.required}")
    @Size(max = 17, message = "{book.isbn.size}")
    private String isbn;

    @NotNull(message = "{book.available.required}")
    private Boolean available;

    // Unico campo cuyo nombre no coincide con la entidad: lo traslada bookMapper a category.idCategory
    @NotNull(message = "{book.idCategory.required}")
    private Integer idCategory;
}
