package com.nikita.cosmocats.mapper;

import com.nikita.cosmocats.domain.Category;
import com.nikita.cosmocats.dto.CategoryCreateRequest;
import com.nikita.cosmocats.dto.CategoryResponse;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public Category toCategory(CategoryCreateRequest request) {
        return new Category(request.name());
    }

    public CategoryResponse toCategoryDto(Category category) {
        return new CategoryResponse(category.getId(), category.getName());
    }
}