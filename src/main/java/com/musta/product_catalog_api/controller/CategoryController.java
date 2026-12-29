package com.musta.product_catalog_api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.musta.product_catalog_api.entity.Category;
import com.musta.product_catalog_api.service.CategoryService;
import com.musta.product_catalog_api.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Category management operations")
public class CategoryController {

   private final CategoryService categoryService;

   public CategoryController(CategoryService categoryService) {
       this.categoryService = categoryService;
   }

   @Operation(summary = "Get all categories")
   @GetMapping
   public ApiResponse<List<Category>> getAllCategories() {
       return new ApiResponse<>(
               true,
               "Categories fetched successfully",
               "SUCCESS",
               categoryService.getAllCategories()
       );
   }

   @Operation(summary = "Create a new category")
   @PreAuthorize("hasRole('ADMIN')")
   @PostMapping
   @ResponseStatus(HttpStatus.CREATED)
   public ApiResponse<Category> createCategory(@Valid @RequestBody Category category) {
       return new ApiResponse<>(
               true,
               "Category created successfully",
               "SUCCESS",
               categoryService.createCategory(new Category(null, category.getName()))
       );
   }

   @Operation(summary = "Get category by ID")
   @GetMapping("/{id}")
   public ApiResponse<Category> getCategoryById(
           @Parameter(description = "Category ID")
           @PathVariable Long id) {
       return new ApiResponse<>(
               true,
               "Category retrieved successfully",
               "SUCCESS",
               categoryService.getCategoryById(id)
       );
   }

   @Operation(summary = "Update category by ID")
   @PreAuthorize("hasRole('ADMIN')")
   @PutMapping("/{id}")
   public ApiResponse<Category> updateCategory(
           @Parameter(description = "Category ID")
           @PathVariable Long id,
           @Valid @RequestBody Category category) {
       return new ApiResponse<>(
               true,
               "Category updated successfully",
               "SUCCESS",
               categoryService.updateCategory(id, category)
       );
   }

   @Operation(summary = "Delete category by ID")
   @PreAuthorize("hasRole('ADMIN')")
   @DeleteMapping("/{id}")
   public ApiResponse<Object> deleteCategory(
           @Parameter(description = "Category ID")
           @PathVariable Long id) {
       categoryService.deleteCategory(id);
       return new ApiResponse<>(
               true,
               "Category deleted successfully",
               "SUCCESS",
               null
       );
   }
}