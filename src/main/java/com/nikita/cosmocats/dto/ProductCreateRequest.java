package com.nikita.cosmocats.dto;

import com.nikita.cosmocats.validation.CosmicWordCheck;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductCreateRequest(
        @NotBlank(message = "Product name must not be blank")
        @Size(min = 3, max = 50, message = "Product name must be between 3 and 50 characters")
        @CosmicWordCheck
        String name,

        @NotNull(message = "Price must not be null")
        @Positive(message = "Field 'price' must be greater than 0.")
        BigDecimal price
) {}