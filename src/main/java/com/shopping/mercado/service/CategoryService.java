package com.shopping.mercado.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.shopping.mercado.dto.category.CategoryDetailResponse;
import com.shopping.mercado.dto.category.CategoryListResponse;
import com.shopping.mercado.dto.category.CreateCategoryRequest;
import com.shopping.mercado.dto.category.UpdateCategoryRequest;
import com.shopping.mercado.entity.Category;
import com.shopping.mercado.entity.Product;
import com.shopping.mercado.repository.CategoryRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    private CategoryListResponse toListResponse(Category c) {
        CategoryListResponse res = new CategoryListResponse();
        res.categoryId = c.getCategoryId();
        res.categoryName = c.getCategoryName();
        res.categoryDescription = c.getCategoryDescription();
        return res;
    }

    private CategoryDetailResponse toDetailResponse(Category c) {
        CategoryDetailResponse res = new CategoryDetailResponse();
        res.categoryId = c.getCategoryId();
        res.categoryName = c.getCategoryName();
        res.categoryDescription = c.getCategoryDescription();
        res.products = c.getProducts()
                .stream()
                .map(Product::getId)
                .toList();
        return res;
    }


    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public CategoryListResponse addCategory(CreateCategoryRequest dto) {
        if (categoryRepository.findCategoriesByCategoryName(dto.categoryName.trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists: " + dto.categoryName);
        }
        Category category = new Category();
        category.setCategoryName(dto.categoryName.trim());
        category.setCategoryDescription(dto.categoryDescription.trim());
        Category saved = categoryRepository.save(category);

        return toListResponse(saved);
    }

    @Cacheable(value = "categories", key = "#id", condition = "#id != null")
    public CategoryDetailResponse getCategoryById(UUID id) {
        System.out.println("Loading Data from Database....");
        return categoryRepository.findById(id)
                .stream()
                .findFirst()
                .map(this::toDetailResponse)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with id: " + id));
    }

    @Cacheable(value = "categories", key = "#name", condition = "#name != null")
    public CategoryDetailResponse getCategoryByName(String name) {
        return categoryRepository.findCategoriesByCategoryName(name)
                .stream()
                .findFirst()
                .map(this::toDetailResponse)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with name: " + name));
    }

    @Cacheable(value = "categories")
    public List<CategoryListResponse> getAllCategories() {
        return categoryRepository.findAll().stream().map(this::toListResponse).toList();
    }

    @Transactional
    @CacheEvict(value = {"categories", "products"}, allEntries = true)
    public void deleteCategoryById(UUID id) {
        Category category = categoryRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with id: " + id));
        categoryRepository.delete(category);
    }

    @Transactional
    @CacheEvict(value = {"categories", "products"}, allEntries = true)
    public CategoryListResponse updateCategory(UUID id, UpdateCategoryRequest dto) {
        Category category = categoryRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with id: " + id));

        if (dto.categoryName != null && !dto.categoryName.isBlank())
            category.setCategoryName(dto.categoryName.trim());

        if (dto.categoryDescription != null && !dto.categoryDescription.isBlank())
            category.setCategoryDescription(dto.categoryDescription.trim());

        categoryRepository.save(category);
        return toListResponse(category);
    }
}
