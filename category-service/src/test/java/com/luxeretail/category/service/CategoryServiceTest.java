package com.luxeretail.category.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.luxeretail.category.dto.CategoryRequest;
import com.luxeretail.category.dto.CategoryResponse;
import com.luxeretail.category.entity.Category;
import com.luxeretail.category.exception.CategoryNotFoundException;
import com.luxeretail.category.exception.DuplicateCategoryException;
import com.luxeretail.category.repository.CategoryRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Mock
    private CategoryRepository repository;

    private CategoryService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
        service = new CategoryService(repository, clock);
    }

    private Category watches() {
        return new Category("Watches", "Luxury watches", NOW);
    }

    @Test
    void createsCategory() {
        when(repository.saveAndFlush(any(Category.class))).thenAnswer(i -> i.getArgument(0));

        CategoryResponse response = service.create(new CategoryRequest("  Watches ", "Luxury watches"));

        assertThat(response.name()).isEqualTo("Watches");
        assertThat(response.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsDuplicateOnCreate() {
        when(repository.existsByNameKey("watches")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CategoryRequest("WATCHES", null)))
                .isInstanceOf(DuplicateCategoryException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void getsAllCategories() {
        when(repository.findAll(Sort.by("id"))).thenReturn(List.of(watches()));

        assertThat(service.findAll()).extracting(CategoryResponse::name).containsExactly("Watches");
    }

    @Test
    void getsCategoryById() {
        when(repository.findById(1L)).thenReturn(Optional.of(watches()));

        assertThat(service.findById(1L).name()).isEqualTo("Watches");
    }

    @Test
    void updatesCategory() {
        Category category = watches();
        when(repository.findById(1L)).thenReturn(Optional.of(category));
        when(repository.saveAndFlush(category)).thenReturn(category);

        CategoryResponse response = service.update(1L, new CategoryRequest("Bags", "Leather"));

        assertThat(response.name()).isEqualTo("Bags");
        assertThat(response.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsDuplicateOnUpdate() {
        when(repository.findById(1L)).thenReturn(Optional.of(watches()));
        when(repository.existsByNameKeyAndIdNot("bags", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, new CategoryRequest("Bags", null)))
                .isInstanceOf(DuplicateCategoryException.class);
    }

    @Test
    void deletesCategory() {
        Category category = watches();
        when(repository.findById(1L)).thenReturn(Optional.of(category));

        service.delete(1L);

        verify(repository).delete(category);
    }

    @Test
    void reportsMissingCategory() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(CategoryNotFoundException.class);
        assertThatThrownBy(() -> service.update(99L, new CategoryRequest("Bags", null)))
                .isInstanceOf(CategoryNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(CategoryNotFoundException.class);
    }
}
