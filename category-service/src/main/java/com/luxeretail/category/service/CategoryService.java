package com.luxeretail.category.service;

import com.luxeretail.category.dto.CategoryRequest;
import com.luxeretail.category.dto.CategoryResponse;
import com.luxeretail.category.entity.Category;
import com.luxeretail.category.exception.CategoryNotFoundException;
import com.luxeretail.category.exception.DuplicateCategoryException;
import com.luxeretail.category.repository.CategoryRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository repository;
    private final Clock clock;

    public CategoryService(CategoryRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        if (repository.existsByNameKey(Category.keyOf(request.name()))) {
            throw new DuplicateCategoryException();
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
        Category category = new Category(request.name(), request.description(), now);
        return CategoryResponse.from(repository.saveAndFlush(category));
    }

    public List<CategoryResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(CategoryResponse::from).toList();
    }

    public CategoryResponse findById(Long id) {
        return CategoryResponse.from(getCategory(id));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getCategory(id);
        if (repository.existsByNameKeyAndIdNot(Category.keyOf(request.name()), id)) {
            throw new DuplicateCategoryException();
        }
        category.update(request.name(), request.description());
        return CategoryResponse.from(repository.saveAndFlush(category));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getCategory(id));
    }

    private Category getCategory(Long id) {
        return repository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }
}
