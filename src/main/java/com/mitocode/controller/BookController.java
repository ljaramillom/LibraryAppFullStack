package com.mitocode.controller;

import com.mitocode.dto.BookDTO;
import com.mitocode.model.Book;
import com.mitocode.service.IBookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("v1/books")
@RequiredArgsConstructor
public class BookController {

    private final IBookService service;
    // Mapper dedicado: traslada idCategory <-> book.category.idCategory
    @Qualifier("bookMapper")
    private final ModelMapper bookMapper;

    @GetMapping
    public ResponseEntity<List<BookDTO>> findAll() throws Exception {
        List<BookDTO> list = service.findAll().stream().map(this::convertToDto).toList();

        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookDTO> findById(@PathVariable Integer id) throws Exception {
        Book book = service.findById(id);

        return ResponseEntity.ok(this.convertToDto(book));
    }

    @PostMapping
    public ResponseEntity<Void> save(@Valid @RequestBody BookDTO dto) throws Exception {
        Book obj = service.save(this.convertToEntity(dto));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(obj.getIdBook()).toUri();

        return ResponseEntity.created(location).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookDTO> update(@PathVariable Integer id, @Valid @RequestBody BookDTO dto) throws Exception {
        Book obj = service.update(id, this.convertToEntity(dto));

        return ResponseEntity.ok(this.convertToDto(obj));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) throws Exception {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private Book convertToEntity(BookDTO dto) {
        return bookMapper.map(dto, Book.class);
    }

    private BookDTO convertToDto(Book obj) {
        return bookMapper.map(obj, BookDTO.class);
    }
}
