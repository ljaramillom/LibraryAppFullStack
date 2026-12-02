package com.mitocode.service.impl;

import com.mitocode.model.Category;
import com.mitocode.repo.ICategoryRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private ICategoryRepo repo;

    @InjectMocks
    private CategoryServiceImpl service;

    @Test
    void saveIgnoresIdFromBodySoItCannotOverwriteAnExistingCategory() throws Exception {
        when(repo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category saved = service.save(new Category(1, "Novela", "Novelas de todo tipo y autor", true));

        assertThat(saved.getIdCategory()).isNull();
    }
}
