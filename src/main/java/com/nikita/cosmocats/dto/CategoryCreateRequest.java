package com.nikita.cosmocats.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryCreateRequest(
        @NotBlank(message = "Category name must not be blank")
        @Size(min = 2, max = 100, message = "Category name must be between 2 and 100 characters")
        String name
) {}