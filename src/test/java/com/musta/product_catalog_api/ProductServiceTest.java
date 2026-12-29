package com.musta.product_catalog_api;

import com.musta.product_catalog_api.dto.ProductRequest;
import com.musta.product_catalog_api.dto.ProductResponse;
import com.musta.product_catalog_api.entity.Category;
import com.musta.product_catalog_api.entity.Product;
import com.musta.product_catalog_api.exception.ResourceNotFoundException;
import com.musta.product_catalog_api.repository.CategoryRepository;
import com.musta.product_catalog_api.repository.ProductRepository;
import com.musta.product_catalog_api.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("ProductService Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    private Product testProduct;
    private Category testCategory;
    private ProductRequest productRequest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        testCategory = new Category(1L, "Electronics");
        testProduct = new Product(1L, "Laptop", "High-end laptop", new BigDecimal("999.99"), 10, testCategory);

        productRequest = new ProductRequest();
        productRequest.setName("Laptop");
        productRequest.setDescription("High-end laptop");
        productRequest.setPrice(new BigDecimal("999.99"));
        productRequest.setStockQuantity(10);
        productRequest.setCategoryId(1L);
    }

    @Test
    @DisplayName("Should create product successfully")
    void testCreateProductSuccess() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        ProductResponse response = productService.createProduct(productRequest);

        assertNotNull(response);
        assertEquals("Laptop", response.getName());
        assertEquals(new BigDecimal("999.99"), response.getPrice());

        verify(categoryRepository).findById(1L);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("Should throw exception when category not found")
    void testCreateProductCategoryNotFound() {
        when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

        productRequest.setCategoryId(999L);
        assertThrows(ResourceNotFoundException.class, () -> productService.createProduct(productRequest));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("Should get product by ID successfully")
    void testGetProductByIdSuccess() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));

        ProductResponse response = productService.getProductById(1L);

        assertNotNull(response);
        assertEquals("Laptop", response.getName());

        verify(productRepository).findById(1L);
    }

    @Test
    @DisplayName("Should throw exception when product not found")
    void testGetProductByIdNotFound() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.getProductById(999L));
        verify(productRepository).findById(999L);
    }

    @Test
    @DisplayName("Should update product successfully")
    void testUpdateProductSuccess() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        ProductResponse response = productService.updateProduct(1L, productRequest);

        assertNotNull(response);
        verify(productRepository).findById(1L);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("Should delete product successfully")
    void testDeleteProductSuccess() {
        when(productRepository.existsById(1L)).thenReturn(true);

        assertDoesNotThrow(() -> productService.deleteProduct(1L));
        verify(productRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Should throw exception when deleting a missing product")
    void testDeleteProductNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> productService.deleteProduct(999L));
        verify(productRepository, never()).deleteById(any());
    }
}
