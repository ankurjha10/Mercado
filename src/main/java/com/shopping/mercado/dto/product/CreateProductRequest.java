package com.shopping.mercado.dto.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CreateProductRequest {
    @NotBlank(message = "Product name is required")
    private String productName;

    private String productDescription;

    @Min(value = 0, message = "Product stock cannot be negative")
    private int productStock;

    @NotNull(message = "Product price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Product price cannot be negative")
    private BigDecimal productPrice;

    @NotNull(message = "Category ID is required")
    private UUID categoryId;
}
