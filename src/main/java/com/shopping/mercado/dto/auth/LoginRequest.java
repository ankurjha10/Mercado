package com.shopping.mercado.dto.auth;

import lombok.Data;

@Data
public class LoginRequest {
    public String identifier;
    public String password;
}
