package com.shopping.mercado;

import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.repository.SellerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndProfileIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestDataHelper helper;
    @Autowired private SellerRepository sellerRepository;

    @BeforeEach
    void setUp() {
        helper.cleanDatabase();
    }

    @Test
    void adminSelfRegistrationIsBlocked() throws Exception {
        String payload = """
                {
                  "name": "Evil Admin",
                  "username": "eviladmin",
                  "email": "evil@example.com",
                  "password": "Password123!",
                  "phoneNumber": "9999999999",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationValidationFailureReturns400WithFieldErrors() throws Exception {
        String invalidPayload = """
                {
                  "username": "ab",
                  "email": "not-an-email",
                  "password": "123",
                  "phoneNumber": ""
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void sellerRegistrationPersistsUnverifiedSellerProfileAndAllowsProfileCompletion() throws Exception {
        String sellerToken = helper.registerAndLogin(
                mockMvc, "seller1", "seller1@example.com", "9000000001", UserRole.SELLER);

        assertThat(sellerRepository.count()).isEqualTo(1);

        // Unverified seller can view their own profile
        mockMvc.perform(get("/api/seller/profile")
                        .header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(false));

        // Seller can complete profile once via POST /api/seller/profile
        String completeProfile = """
                {
                  "storeName": "Ankur Electronics",
                  "storeLogoUrl": "https://example.com/logo.png",
                  "storeDescription": "Best electronics",
                  "phoneNumber": "9000000001",
                  "gstNumber": "22AAAAA0000A1Z5"
                }
                """;

        mockMvc.perform(post("/api/seller/profile")
                        .header("Authorization", sellerToken)
                        .contentType(APPLICATION_JSON)
                        .content(completeProfile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.storeName").value("Ankur Electronics"))
                .andExpect(jsonPath("$.verified").value(false));

        // Second POST returns 409 Conflict
        mockMvc.perform(post("/api/seller/profile")
                        .header("Authorization", sellerToken)
                        .contentType(APPLICATION_JSON)
                        .content(completeProfile))
                .andExpect(status().isConflict());
    }

    @Test
    void customerProfileCrudChangePasswordAndDeactivation() throws Exception {
        String token = helper.registerAndLogin(
                mockMvc, "cust1", "cust1@example.com", "9000000002", UserRole.CUSTOMER);

        // Get profile
        mockMvc.perform(get("/api/profile")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("cust1"))
                .andExpect(jsonPath("$.active").value(true));

        // Update profile
        String updateProfile = """
                {
                  "name": "Updated Customer",
                  "email": "cust1.new@example.com",
                  "phoneNumber": "9000000099"
                }
                """;
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", token)
                        .contentType(APPLICATION_JSON)
                        .content(updateProfile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Customer"))
                .andExpect(jsonPath("$.email").value("cust1.new@example.com"));

        // Change password
        String changePwd = """
                {
                  "currentPassword": "Password123!",
                  "newPassword": "NewPassword456!"
                }
                """;
        mockMvc.perform(patch("/api/profile/password")
                        .header("Authorization", token)
                        .contentType(APPLICATION_JSON)
                        .content(changePwd))
                .andExpect(status().isOk());

        // Old password fails login with 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"identifier\":\"cust1\",\"password\":\"Password123!\"}"))
                .andExpect(status().isUnauthorized());

        // New password succeeds
        mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"identifier\":\"cust1\",\"password\":\"NewPassword456!\"}"))
                .andExpect(status().isOk());

        // Deactivate account -> existing token is rejected on subsequent requests
        mockMvc.perform(delete("/api/profile")
                        .header("Authorization", token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/profile")
                        .header("Authorization", token))
                .andExpect(status().isUnauthorized());
    }
}
