package com.mitocode.repo;

import com.mitocode.model.Category;

public interface ICategoryRepo extends IGenericRepo<Category, Integer> {

    // Alta: ¿ya existe una categoria con ese nombre?
    boolean existsByNameIgnoreCase(String name);

    // Edicion: ¿otra categoria (distinta de la que se edita) ya usa ese nombre?
    boolean existsByNameIgnoreCaseAndIdCategoryNot(String name, Integer idCategory);
}
