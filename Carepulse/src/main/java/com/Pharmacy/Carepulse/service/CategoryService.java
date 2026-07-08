package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Category;
import java.util.List;
import java.util.Optional;

public interface CategoryService {
    Category saveCategory(Category category);
    Optional<Category> getCategoryById(Long id);
    Optional<Category> getCategoryByName(String name);
    List<Category> getAllCategories();
    List<Category> searchCategories(String query);
    void deleteCategory(Long id);
}
