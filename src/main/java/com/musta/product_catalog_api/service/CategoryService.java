package com.musta.product_catalog_api.service;

import com.musta.product_catalog_api.exception.ConflictException;
import com.musta.product_catalog_api.repository.ProductRepository;

import com.musta.product_catalog_api.entity.Category;
import com.musta.product_catalog_api.exception.ResourceNotFoundException;
import com.musta.product_catalog_api.repository.CategoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

   private static final Logger logger = LoggerFactory.getLogger(CategoryService.class);
   private final CategoryRepository categoryRepository;
   private final ProductRepository productRepository;

   public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
       this.productRepository = productRepository;
       this.categoryRepository = categoryRepository;
   }

   public List<Category> getAllCategories() {
       logger.debug("Fetching all categories");
       return categoryRepository.findAll();
   }

   public Category createCategory(Category category) {
       logger.info("Creating category: {}", category.getName());

       if (categoryRepository.existsByNameIgnoreCase(category.getName())) {
           throw new ConflictException("Category already exists");
       }
       Category savedCategory = categoryRepository.save(category);
       logger.info("Category created with ID: {}", savedCategory.getId());
       return savedCategory;
   }

   public Category getCategoryById(Long id) {
       logger.debug("Fetching category by ID: {}", id);
       return categoryRepository.findById(id)
              .orElseThrow(() -> {
                  logger.warn("Category not found with ID: {}", id);
                  return new ResourceNotFoundException("Category not found");
              });
   }

   public Category updateCategory(Long id, Category updatedCategory) {
       logger.info("Updating category with ID: {}", id);

       Category category = categoryRepository.findById(id)
              .orElseThrow(() -> {
                  logger.error("Category not found for update with ID: {}", id);
                  return new ResourceNotFoundException("Category not found");
              });

       if (!category.getName().equalsIgnoreCase(updatedCategory.getName())
               && categoryRepository.existsByNameIgnoreCase(updatedCategory.getName())) {
           throw new ConflictException("Category already exists");
       }
       category.setName(updatedCategory.getName());
       Category updated = categoryRepository.save(category);
       logger.info("Category updated successfully with ID: {}", id);
       return updated;
   }

   public void deleteCategory(Long id) {
       logger.info("Deleting category with ID: {}", id);
       if (!categoryRepository.existsById(id)) {
           throw new ResourceNotFoundException("Category not found");
       }
       if (productRepository.existsByCategoryId(id)) {
           throw new ConflictException("Category still has products");
       }
       categoryRepository.deleteById(id);
       logger.info("Category deleted successfully with ID: {}", id);
   }
}