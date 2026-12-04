package com.shopping.mercado.dto.product;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadImageResponse {
    private UUID id;
    private String imageUrl;
    private Integer displayOrder;
    private Boolean isPrimary;
}
