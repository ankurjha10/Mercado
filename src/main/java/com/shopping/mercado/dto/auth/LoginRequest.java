package com.shopping.mercado.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "Identifier is required")
    public String identifier;

    @NotBlank(message = "Password is required")
    public String password;
}
