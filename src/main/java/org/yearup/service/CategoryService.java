package org.yearup.service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.yearup.models.Category;
import org.yearup.repository.CategoryRepository;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService
{
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository)
    {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getAllCategories()
    {
        //* get all categories
        return categoryRepository.findAll();
    }

    public Category getById(int categoryId)
    {
        //* get category by id
        return categoryRepository.findById(categoryId)
                .orElse(null);
    }

    public ResponseEntity<Category> createCategory(Category category) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryRepository.save(category));
    }

    public Category updateCategory(int id, Category category) {
        //?get the product we are trying to get from the db or we say we couldn't find it
        Category existingCategory = categoryRepository.findById(id).
                orElseThrow(() -> new RuntimeException("product not found"));
        //*update the existing products with the data from the updated passed in
        existingCategory.setName(category.getName());
        existingCategory.setDescription(category.getDescription());

        return categoryRepository.save(category);
    }

    public void delete(int id) {
        categoryRepository.deleteById(id);
    }
}
