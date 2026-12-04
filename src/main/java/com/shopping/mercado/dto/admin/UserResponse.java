package com.shopping.mercado.dto.admin;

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
public class UserResponse {
    private UUID userId;
    private String name;
    private String username;
    private String email;
    private String phoneNumber;
    private String role;
    private boolean isActive;
    private LocalDateTime createdAt;
}
