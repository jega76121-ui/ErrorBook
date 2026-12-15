package com.errorbook.service;

import com.errorbook.dto.CategoryDto;
import com.errorbook.dto.CategoryRequest;
import com.errorbook.entity.Category;
import com.errorbook.exception.ConflictException;
import com.errorbook.exception.DuplicateResourceException;
import com.errorbook.exception.ResourceNotFoundException;
import com.errorbook.repository.CategoryRepository;
import com.errorbook.repository.ErrorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private static final String DEFAULT_ICON = "bi-bug";

    private final CategoryRepository categoryRepository;
    private final ErrorRepository errorRepository;

    public CategoryService(CategoryRepository categoryRepository, ErrorRepository errorRepository) {
        this.categoryRepository = categoryRepository;
        this.errorRepository = errorRepository;
    }

    @Transactional
    public List<CategoryDto> findAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional
    public CategoryDto create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new DuplicateResourceException("A category named '" + name + "' already exists.");
        }
        Category category = new Category();
        apply(category, request, name);
        return toDto(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest request) {
        Category category = load(id);
        String name = request.name().trim();
        Optional<Category> same = categoryRepository.findByNameIgnoreCase(name);
        if (same.isPresent() && !same.get().getId().equals(id)) {
            throw new DuplicateResourceException("A category named '" + name + "' already exists.");
        }
        apply(category, request, name);
        return toDto(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public void delete(Long id) {
        Category category = load(id);
        long used = errorRepository.countByCategoryId(id);
        if (used > 0) {
            throw new ConflictException("Cannot delete '" + category.getName() + "': " + used
                    + " error(s) still use it. Move or delete those errors first.");
        }
        categoryRepository.delete(category);
    }

    private Category load(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category " + id + " was not found."));
    }

    private void apply(Category category, CategoryRequest request, String name) {
        category.setName(name);
        category.setDescription(request.description() == null || request.description().isBlank() ? null : request.description().trim());
        category.setIcon(request.icon() == null || request.icon().isBlank() ? DEFAULT_ICON : request.icon());
    }

    private CategoryDto toDto(Category c) {
        return new CategoryDto(c.getId(), c.getName(), c.getDescription(), c.getIcon(), errorRepository.countByCategoryId(c.getId()));
    }
}
