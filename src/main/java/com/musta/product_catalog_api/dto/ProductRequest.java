package com.musta.product_catalog_api.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public class ProductRequest {

    @NotBlank(message = "Product name is required")
@Size(max = 120, message = "Name cannot be longer than 120 characters")
private String name;

@NotBlank(message = "Description is required")
@Size(max = 255, message = "Description cannot be longer than 255 characters")
private String description;

@Positive(message = "Price must be greater than zero")
@NotNull(message = "Price is required")
@Digits(integer = 8, fraction = 2, message = "Price can have up to 8 digits and 2 decimals")
private BigDecimal price;

@PositiveOrZero(message = "Stock quantity cannot be negative")
@NotNull(message = "Stock quantity is required")
private Integer stockQuantity;

@NotNull(message = "Category is required")
private Long categoryId;

    public ProductRequest() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    
}