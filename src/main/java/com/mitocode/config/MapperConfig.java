package com.mitocode.config;

import com.mitocode.dto.BookDTO;
import com.mitocode.dto.CategoryDTO;
import com.mitocode.model.Book;
import com.mitocode.model.Category;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MapperConfig {

    // Client y Reservation usan nombres iguales en DTO y entidad: basta el mapper por defecto
    @Bean
    public ModelMapper defaultMapper() {
        return new ModelMapper();
    }

    @Bean
    public ModelMapper categoryMapper() {
        ModelMapper modelMapper = new ModelMapper();

        // ESCRITURA POST PUT
        modelMapper.createTypeMap(CategoryDTO.class, Category.class)
                .addMapping(CategoryDTO::getNameCategory, Category::setName)
                .addMapping(CategoryDTO::getDescriptionCategory, Category::setDescription)
                .addMapping(CategoryDTO::getEnabledCategory, Category::setEnabled);

        // LECTURA GET
        modelMapper.createTypeMap(Category.class, CategoryDTO.class)
                .addMapping(Category::getName, CategoryDTO::setNameCategory)
                .addMapping(Category::getDescription, CategoryDTO::setDescriptionCategory)
                .addMapping(Category::getEnabled, CategoryDTO::setEnabledCategory);

        return modelMapper;
    }

    @Bean
    public ModelMapper bookMapper() {
        ModelMapper modelMapper = new ModelMapper();

        // ESCRITURA POST PUT
        // Mapeo profundo: el idCategory del DTO se asigna a book.category.idCategory.
        // Se crea la categoria si no existe, para no provocar NullPointerException.
        modelMapper.createTypeMap(BookDTO.class, Book.class)
                .addMappings(m -> m.<Integer>map(BookDTO::getIdCategory, (dest, v) -> {
                    if (dest.getCategory() == null) {
                        dest.setCategory(new Category());
                    }
                    dest.getCategory().setIdCategory(v);
                }));

        // LECTURA GET
        modelMapper.createTypeMap(Book.class, BookDTO.class)
                .addMapping(src -> src.getCategory().getIdCategory(), BookDTO::setIdCategory);

        return modelMapper;
    }
}
