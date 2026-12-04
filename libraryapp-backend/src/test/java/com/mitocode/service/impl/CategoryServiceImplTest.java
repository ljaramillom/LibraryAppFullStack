package com.mitocode.service.impl;

import com.mitocode.exception.ConflictException;
import com.mitocode.model.Category;
import com.mitocode.repo.ICategoryRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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

    @Test
    void saveTrimsNameAndDescription() throws Exception {
        when(repo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category saved = service.save(new Category(null, " Novela ", "  Novelas de todo tipo y autor ", true));

        assertThat(saved.getName()).isEqualTo("Novela");
        assertThat(saved.getDescription()).isEqualTo("Novelas de todo tipo y autor");
        verify(repo).existsByNameIgnoreCase("Novela");
    }

    @Test
    void saveNameWithSpacesMatchingExistingCategoryThrowsConflict() {
        when(repo.existsByNameIgnoreCase("Novela")).thenReturn(true);

        assertThatThrownBy(() -> service.save(new Category(null, " Novela ", "Novelas de todo tipo y autor", true)))
                .isInstanceOf(ConflictException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void updateTrimsNameBeforeDuplicateCheck() throws Exception {
        when(repo.findById(3)).thenReturn(Optional.of(new Category(3, "Novela", "Novelas de todo tipo y autor", true)));
        when(repo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category updated = service.update(3, new Category(null, " Novela negra ", "Novelas de todo tipo y autor ", true));

        assertThat(updated.getName()).isEqualTo("Novela negra");
        assertThat(updated.getDescription()).isEqualTo("Novelas de todo tipo y autor");
        verify(repo).existsByNameIgnoreCaseAndIdCategoryNot("Novela negra", 3);
    }
}
