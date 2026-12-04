package com.shopping.mercado.dto.wishlist;

import com.shopping.mercado.dto.product.ProductListResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistItemResponse {
    private UUID wishlistItemId;
    private LocalDateTime addedAt;
    private ProductListResponse product;
}
