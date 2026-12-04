package com.mitocode.service.impl;

import com.mitocode.exception.ConflictException;
import com.mitocode.model.Category;
import com.mitocode.repo.IBookRepo;
import com.mitocode.repo.ICategoryRepo;
import com.mitocode.repo.IGenericRepo;
import com.mitocode.service.ICategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl extends CRUDImpl<Category, Integer> implements ICategoryService {

    private final ICategoryRepo repo;
    private final IBookRepo bookRepo;
    private final MessageSource messageSource;

    @Override
    protected IGenericRepo<Category, Integer> getRepo() {
        return repo;
    }

    @Override
    public Category save(Category category) throws Exception {
        // Un id en el body de un POST no debe convertir el alta en una edicion
        category.setIdCategory(null);
        normalize(category);
        if (repo.existsByNameIgnoreCase(category.getName())) {
            throw new ConflictException("Ya existe una categoría con el nombre: " + category.getName());
        }
        return super.save(category);
    }

    @Override
    public Category update(Integer id, Category category) throws Exception {
        // Primero el 404 si el id no existe; despues el 409 por nombre repetido
        this.findById(id);
        normalize(category);
        if (repo.existsByNameIgnoreCaseAndIdCategoryNot(category.getName(), id)) {
            throw new ConflictException("Ya existe una categoría con el nombre: " + category.getName());
        }
        return super.update(id, category);
    }

    @Override
    public void delete(Integer id) throws Exception {
        // 404 si no existe; 409 si tiene libros (la FK fk_book_category sin ON DELETE lo rechazaria con un 500)
        this.findById(id);
        if (bookRepo.existsByCategoryIdCategory(id)) {
            throw new ConflictException(messageSource.getMessage(
                    "category.delete.hasBooks", new Object[]{String.valueOf(id)}, LocaleContextHolder.getLocale()));
        }
        super.delete(id);
    }

    // Nombre y descripcion sin espacios alrededor; el chequeo de duplicados compara ya el valor recortado
    private void normalize(Category category) {
        if (category.getName() != null) {
            category.setName(category.getName().trim());
        }
        if (category.getDescription() != null) {
            category.setDescription(category.getDescription().trim());
        }
    }
}
