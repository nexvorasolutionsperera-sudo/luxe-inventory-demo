package com.luxeretail.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        @Pattern(regexp = "^$|^[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}\\u200D &'/,.()-]*$",
                message = "Name must start with a letter or number and use only letters, numbers, spaces and &'/,.()-")
        String name,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description) {

    /** Removes surrounding spaces before validation runs. */
    public CategoryRequest {
        name = name == null ? null : name.strip();
        description = description == null ? null : description.strip();
    }
}
