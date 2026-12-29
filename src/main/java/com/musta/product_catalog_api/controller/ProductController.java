package com.musta.product_catalog_api.controller;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;

import com.musta.product_catalog_api.dto.ProductRequest;
import com.musta.product_catalog_api.dto.ProductResponse;
import com.musta.product_catalog_api.service.ProductService;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.musta.product_catalog_api.dto.ApiResponse;
import com.musta.product_catalog_api.dto.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
    

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product management operations")
public class ProductController {

    private final ProductService productService;


    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "Create a new product")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request) {

        ProductResponse response = productService.createProduct(request);

        return new ApiResponse<>(
                true,
                "Product created successfully",
                "SUCCESS",
                response
        );
    }
    
    @Operation(summary = "Get products with pagination, sorting, filtering and search")
    @GetMapping
    public ApiResponse<PageResponse<ProductResponse>> getProducts(

            @RequestParam(required = false) Long categoryId,

            @RequestParam(required = false) String keyword,

            @Parameter(description = "Minimum price")
            @RequestParam(required = false) BigDecimal minPrice,

            @Parameter(description = "Maximum price")
            @RequestParam(required = false) BigDecimal maxPrice,

            @Parameter(description = "Only products in stock")
            @RequestParam(required = false) Boolean inStock,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size,

            @Parameter(description = "Sort by: id, name, price or stockQuantity")
            @RequestParam(defaultValue = "id") String sortBy,

            @Parameter(description = "Sort direction: asc or desc")
            @RequestParam(defaultValue = "asc") String direction
    ) {

        return new ApiResponse<>(
                true,
                "Products fetched successfully",
                "SUCCESS",
                productService.getProducts(
                        categoryId,
                        keyword,
                        minPrice,
                        maxPrice,
                        inStock,
                        page,
                        size,
                        sortBy,
                        direction
                )
        );
    }

    @Operation(summary = "Get product by ID")
    @GetMapping("/{id}")
    public ApiResponse<ProductResponse> getProductById(
            @Parameter(description = "Product ID")
            @PathVariable Long id) {

        ProductResponse response = productService.getProductById(id);

        return new ApiResponse<>(
                true,
                "Product retrieved successfully",
                "SUCCESS",
                response
        );
    }
    
    @Operation(summary = "Update product by ID")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ApiResponse<ProductResponse> updateProduct(
            @Parameter(description = "Product ID")
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {

        ProductResponse response =
                productService.updateProduct(id, request);

        return new ApiResponse<>(
                true,
                "Product updated successfully",
                "SUCCESS",
                response
        );
    }
    
    @Operation(summary = "Delete product by ID")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ApiResponse<Object> deleteProduct(
            @Parameter(description = "Product ID")
            @PathVariable Long id) {

        productService.deleteProduct(id);

        return new ApiResponse<>(
                true,
                "Product deleted successfully",
                "SUCCESS",
                null
        );
    }
}
