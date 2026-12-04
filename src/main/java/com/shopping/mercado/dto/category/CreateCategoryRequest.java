package com.shopping.mercado.dto.category;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateCategoryRequest {
    @NotBlank(message = "Category name is required")
    public String categoryName;

    @NotBlank(message = "Category description is required")
    public String categoryDescription;
}
