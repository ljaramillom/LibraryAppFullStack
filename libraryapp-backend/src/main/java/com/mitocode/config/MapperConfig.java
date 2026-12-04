package com.mitocode.config;

import com.mitocode.dto.BookDTO;
import com.mitocode.dto.CategoryDTO;
import com.mitocode.dto.ReservationDTO;
import com.mitocode.dto.ReservationDetailDTO;
import com.mitocode.model.Book;
import com.mitocode.model.Category;
import com.mitocode.model.Reservation;
import com.mitocode.model.ReservationDetail;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MapperConfig {

    // Client usa nombres iguales en DTO y entidad: basta el mapper por defecto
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
        // ModelMapper crea la Category intermedia; no usar un if dentro del lambda: solo se graba la ruta
        modelMapper.createTypeMap(BookDTO.class, Book.class)
                .addMappings(m -> m.<Integer>map(BookDTO::getIdCategory, (dest, v) -> dest.getCategory().setIdCategory(v)));

        // LECTURA GET
        modelMapper.createTypeMap(Book.class, BookDTO.class)
                .addMapping(src -> src.getCategory().getIdCategory(), BookDTO::setIdCategory);

        return modelMapper;
    }

    @Bean
    public ModelMapper reservationMapper() {
        ModelMapper modelMapper = new ModelMapper();

        // ESCRITURA POST PUT
        // Lineas: el idBook del DTO se asigna a detail.book.idBook.
        // detail.reservation se omite: el servicio enlaza cada linea con su reserva
        // (sin el skip, ModelMapper ve idBook e idDetail como candidatos para reservation.idReservation y falla).
        modelMapper.emptyTypeMap(ReservationDetailDTO.class, ReservationDetail.class)
                .addMappings(m -> m.skip(ReservationDetail::setReservation))
                // ModelMapper crea el Book intermedio; no usar un if dentro del lambda: solo se graba la ruta
                .addMappings(m -> m.<Integer>map(ReservationDetailDTO::getIdBook, (dest, v) -> dest.getBook().setIdBook(v)))
                .implicitMappings();

        // Cabecera: el idClient del DTO se asigna a reservation.client.idClient.
        // La lista details usa el TypeMap de las lineas definido arriba.
        modelMapper.createTypeMap(ReservationDTO.class, Reservation.class)
                .addMappings(m -> m.<Integer>map(ReservationDTO::getIdClient, (dest, v) -> dest.getClient().setIdClient(v)));

        // LECTURA GET
        // Ademas de los ids, el listado lleva nombre del cliente y titulo, autor e ISBN de cada libro
        modelMapper.createTypeMap(ReservationDetail.class, ReservationDetailDTO.class)
                .addMapping(src -> src.getBook().getIdBook(), ReservationDetailDTO::setIdBook)
                .addMapping(src -> src.getBook().getTitle(), ReservationDetailDTO::setTitle)
                .addMapping(src -> src.getBook().getAuthor(), ReservationDetailDTO::setAuthor)
                .addMapping(src -> src.getBook().getIsbn(), ReservationDetailDTO::setIsbn);

        modelMapper.createTypeMap(Reservation.class, ReservationDTO.class)
                .addMapping(src -> src.getClient().getIdClient(), ReservationDTO::setIdClient)
                .addMapping(src -> src.getClient().getFirstName(), ReservationDTO::setClientFirstName)
                .addMapping(src -> src.getClient().getLastName(), ReservationDTO::setClientLastName)
                .addMapping(src -> src.getClient().getDni(), ReservationDTO::setClientDni);

        return modelMapper;
    }
}
