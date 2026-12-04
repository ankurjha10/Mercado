package com.shopping.mercado;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndAdminIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestDataHelper helper;
    @Autowired private ObjectMapper objectMapper;

    private String adminToken;
    private User adminUser;
    private String customerToken;
    private User customerUser;
    private String sellerToken;

    @BeforeEach
    void setUp() throws Exception {
        helper.cleanDatabase();
        adminUser = helper.createUser("admin1", "admin1@example.com", "8000000001", UserRole.ADMIN);
        adminToken = helper.tokenFor(adminUser);

        customerToken = helper.registerAndLogin(
                mockMvc, "custA", "custa@example.com", "8000000002", UserRole.CUSTOMER);
        customerUser = null; // fetched via admin users endpoint when needed

        sellerToken = helper.registerAndLogin(
                mockMvc, "sellerA", "sellera@example.com", "8000000003", UserRole.SELLER);
    }

    @Test
    void actuatorHealthAndPublicRoutesWorkWhileProtectedRoutesEnforceRoles() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/healthCheck"))
                .andExpect(status().isOk());

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());

        // Customer cannot access admin, seller, or admin category mutations
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/seller/profile")
                        .header("Authorization", customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/categories")
                        .header("Authorization", customerToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"categoryName\":\"Books\",\"categoryDescription\":\"All books\"}"))
                .andExpect(status().isForbidden());

        // Customer cannot access /actuator/metrics
        mockMvc.perform(get("/actuator/metrics")
                        .header("Authorization", customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminManagesCategoriesSellersAndUsers() throws Exception {
        // Create category
        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header("Authorization", adminToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"categoryName\":\"Electronics\",\"categoryDescription\":\"Gadgets\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString())
                .get("categoryId").asText();

        // Update category (PATCH restricted to ADMIN)
        mockMvc.perform(patch("/api/categories/id/" + categoryId)
                        .header("Authorization", customerToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"categoryName\":\"Consumer Electronics\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/categories/id/" + categoryId)
                        .header("Authorization", adminToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"categoryName\":\"Consumer Electronics\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("Consumer Electronics"));

        // List & verify/unverify seller
        MvcResult sellersRes = mockMvc.perform(get("/api/admin/sellers")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andReturn();
        String sellerId = objectMapper.readTree(sellersRes.getResponse().getContentAsString())
                .get("content").get(0).get("sellerId").asText();

        mockMvc.perform(patch("/api/admin/sellers/" + sellerId + "/verify")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));

        mockMvc.perform(patch("/api/admin/sellers/" + sellerId + "/unverify")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(false));

        // Admin cannot deactivate self
        mockMvc.perform(patch("/api/admin/users/" + adminUser.getUserId() + "/status?active=false")
                        .header("Authorization", adminToken))
                .andExpect(status().isBadRequest());

        // Filter users by role=CUSTOMER and deactivate customer
        MvcResult usersRes = mockMvc.perform(get("/api/admin/users?role=CUSTOMER")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andReturn();
        String custId = objectMapper.readTree(usersRes.getResponse().getContentAsString())
                .get("content").get(0).get("userId").asText();

        mockMvc.perform(patch("/api/admin/users/" + custId + "/status?active=false")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Suspended customer token no longer authenticates
        mockMvc.perform(get("/api/profile")
                        .header("Authorization", customerToken))
                .andExpect(status().isUnauthorized());
    }
}
