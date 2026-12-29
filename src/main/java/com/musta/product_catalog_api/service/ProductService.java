package com.musta.product_catalog_api.service;

import java.math.BigDecimal;
import java.util.Set;

import com.musta.product_catalog_api.dto.PageResponse;
import com.musta.product_catalog_api.dto.ProductRequest;
import com.musta.product_catalog_api.dto.ProductResponse;
import com.musta.product_catalog_api.entity.Category;
import com.musta.product_catalog_api.entity.Product;
import com.musta.product_catalog_api.exception.ResourceNotFoundException;
import com.musta.product_catalog_api.repository.CategoryRepository;
import com.musta.product_catalog_api.repository.ProductRepository;
import com.musta.product_catalog_api.specification.ProductSpecification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductService.class);
    private static final Set<String> SORT_FIELDS = Set.of("id", "name", "price", "stockQuantity");
    private static final int MAX_PAGE_SIZE = 100;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    public ProductResponse createProduct(ProductRequest request) {
        logger.info("Creating product: {}", request.getName());

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> {
                    logger.error("Category not found with ID: {}", request.getCategoryId());
                    return new ResourceNotFoundException("Category not found");
                });

        Product product = new Product();
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(category);

        Product savedProduct = productRepository.save(product);
        logger.info("Product created with ID: {}", savedProduct.getId());
        return mapToResponse(savedProduct);
    }

    public List<ProductResponse> getAllProducts() {
        logger.debug("Fetching all products");
        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public ProductResponse getProductById(Long id) {
        logger.debug("Fetching product by ID: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Product not found with ID: {}", id);
                    return new ResourceNotFoundException("Product not found");
                });

        return mapToResponse(product);
    }

    public ProductResponse updateProduct(Long id, ProductRequest request) {
        logger.info("Updating product with ID: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> {
                    logger.error("Product not found for update with ID: {}", id);
                    return new ResourceNotFoundException("Product not found");
                });

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> {
                    logger.error("Category not found during product update with ID: {}", request.getCategoryId());
                    return new ResourceNotFoundException("Category not found");
                });

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(category);

        Product updatedProduct = productRepository.save(product);
        logger.info("Product updated successfully with ID: {}", id);
        return mapToResponse(updatedProduct);
    }

    public void deleteProduct(Long id) {
        logger.info("Deleting product with ID: {}", id);
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product not found");
        }
        productRepository.deleteById(id);
        logger.info("Product deleted successfully with ID: {}", id);
    }

    public PageResponse<ProductResponse> getProducts(
            Long categoryId,
            String keyword,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStock,
            int page,
            int size,
            String sortBy,
            String direction) {

        logger.debug("Fetching products with filters - categoryId: {}, keyword: {}, minPrice: {}, maxPrice: {}, inStock: {}, page: {}, size: {}, sortBy: {}, direction: {}",
                categoryId, keyword, minPrice, maxPrice, inStock, page, size, sortBy, direction);

        if (!SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException("sortBy must be one of: id, name, price, stockQuantity");
        }
        if (!direction.equalsIgnoreCase("asc") && !direction.equalsIgnoreCase("desc")) {
            throw new IllegalArgumentException("direction must be asc or desc");
        }
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page must be 0 or more, and size between 1 and " + MAX_PAGE_SIZE);
        }

        // The id breaks ties, so a product never appears on two pages
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy).and(Sort.by("id"));

        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<Product> spec = Specification
                .where(ProductSpecification.hasCategory(categoryId))
                .and(ProductSpecification.hasKeyword(keyword))
                .and(ProductSpecification.hasMinPrice(minPrice))
                .and(ProductSpecification.hasMaxPrice(maxPrice))
                .and(ProductSpecification.isInStock(inStock));

        Page<Product> products = productRepository.findAll(spec, pageable);
        logger.debug("Products fetched - total elements: {}, total pages: {}", products.getTotalElements(), products.getTotalPages());

        return new PageResponse<>(
                products.map(this::mapToResponse)
        );
    }

    private ProductResponse mapToResponse(Product product) {

        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setPrice(product.getPrice());
        response.setStockQuantity(product.getStockQuantity());

        response.setCategoryId(product.getCategory().getId());
        response.setCategoryName(product.getCategory().getName());

        return response;
    }
}