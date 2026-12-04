package com.shopping.mercado.dto.product;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
public class ProductDetailResponse {
    public UUID productId;
    public String productName;
    public String productDescription;
    public UUID categoryId;
    public String categoryName;
    public BigDecimal productPrice;
    public int productStock;
    public String productImage;
    public List<UploadImageResponse> images;
    public UUID sellerId;
    public String storeName;
    public Double averageRating;
    public Long reviewCount;
}
