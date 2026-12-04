package com.shopping.mercado.dto.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class UpdateProductRequest {
    public String productName;
    public String productDescription;

    @DecimalMin(value = "0.0", inclusive = true, message = "Product price cannot be negative")
    public BigDecimal productPrice;

    public UUID categoryId;
    public String productImage;

    @Min(value = 0, message = "Product stock cannot be negative")
    public Integer productStock;
}
