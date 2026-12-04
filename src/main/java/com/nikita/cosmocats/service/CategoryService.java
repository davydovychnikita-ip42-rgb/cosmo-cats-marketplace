package com.nikita.cosmocats.service;

import com.nikita.cosmocats.domain.Category;
import com.nikita.cosmocats.dto.CategoryCreateRequest;
import com.nikita.cosmocats.dto.CategoryResponse;
import com.nikita.cosmocats.exception.CategoryNotFoundException;
import com.nikita.cosmocats.mapper.CategoryMapper;
import com.nikita.cosmocats.repository.CategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(CategoryRepository categoryRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    @Transactional
    public CategoryResponse createCategory(CategoryCreateRequest request) {
        Category saved = categoryRepository.save(categoryMapper.toCategory(request));
        return categoryMapper.toCategoryDto(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAll(Sort.by("id")).stream()
                .map(categoryMapper::toCategoryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
        return categoryMapper.toCategoryDto(category);
    }

    @Transactional
    public void deleteById(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new CategoryNotFoundException(id);
        }
        categoryRepository.deleteById(id);
    }
}