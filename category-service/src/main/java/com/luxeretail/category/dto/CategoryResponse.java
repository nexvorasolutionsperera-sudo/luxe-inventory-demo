package com.luxeretail.category.dto;

import com.luxeretail.category.entity.Category;
import java.time.LocalDateTime;

public record CategoryResponse(Long id, String name, String description, LocalDateTime createdAt) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(),
                category.getDescription(), category.getCreatedAt());
    }
}
