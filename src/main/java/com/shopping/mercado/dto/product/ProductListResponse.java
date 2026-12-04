package com.shopping.mercado.dto.product;

import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class ProductListResponse {
    public UUID productId;
    public String productName;
    public BigDecimal productPrice;
    public String productImage;
    public String productCategory;
    public int productStock;
    public UUID sellerId;
    public String storeName;
    public Double averageRating;
    public Long reviewCount;
}
