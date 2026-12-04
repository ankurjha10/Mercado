package com.shopping.mercado;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopping.mercado.entity.Category;
import com.shopping.mercado.entity.Product;
import com.shopping.mercado.entity.Seller;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.repository.CategoryRepository;
import com.shopping.mercado.repository.ProductRepository;
import com.shopping.mercado.repository.SellerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AddressCartOrderReturnIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestDataHelper helper;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private SellerRepository sellerRepository;
    @Autowired private ProductRepository productRepository;

    private String adminToken;
    private String sellerToken;
    private String cust1Token;
    private String cust2Token;
    private Product product;

    @BeforeEach
    void setUp() {
        helper.cleanDatabase();
        User admin = helper.createUser("admin_ord", "admin_ord@example.com", "7000000001", UserRole.ADMIN);
        adminToken = helper.tokenFor(admin);

        User sellerUser = helper.createUser("seller_ord", "seller_ord@example.com", "7000000002", UserRole.SELLER);
        sellerToken = helper.tokenFor(sellerUser);

        Seller seller = sellerRepository.save(Seller.builder()
                .user(sellerUser)
                .storeName("OrderStore")
                .storeDescription("Store desc")
                .storeLogoUrl("https://example.com/logo.png")
                .gstNumber("22BBBBB0000B1Z5")
                .phoneNumber("7000000002")
                .isVerified(true)
                .build());

        Category category = new Category();
        category.setCategoryName("Audio");
        category.setCategoryDescription("Audio devices");
        category = categoryRepository.save(category);

        Product p = new Product();
        p.setName("Wireless Headphones");
        p.setDescription("ANC headphones");
        p.setPrice(new BigDecimal("199.99"));
        p.setStock(10);
        p.setCategory(category);
        p.setSeller(seller);
        product = productRepository.save(p);

        User cust1 = helper.createUser("cust1_ord", "cust1_ord@example.com", "7000000003", UserRole.CUSTOMER);
        cust1Token = helper.tokenFor(cust1);

        User cust2 = helper.createUser("cust2_ord", "cust2_ord@example.com", "7000000004", UserRole.CUSTOMER);
        cust2Token = helper.tokenFor(cust2);
    }

    @Test
    void addressOwnershipAndCartIdorProtectionWorkEndToEnd() throws Exception {
        // Customer 1 creates an address
        String addrJson = """
                {
                  "fullName": "Cust One",
                  "phoneNumber": "7000000003",
                  "addressLine1": "123 Main St",
                  "city": "Bengaluru",
                  "state": "KA",
                  "postalCode": "560001",
                  "country": "India",
                  "default": false
                }
                """;
        MvcResult addrRes = mockMvc.perform(post("/api/address")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content(addrJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.default").value(true))
                .andReturn();
        String addressId = objectMapper.readTree(addrRes.getResponse().getContentAsString())
                .get("addressId").asText();

        // Customer 2 cannot read or delete Customer 1's address
        mockMvc.perform(get("/api/address/" + addressId)
                        .header("Authorization", cust2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/address/" + addressId)
                        .header("Authorization", cust2Token))
                .andExpect(status().isForbidden());

        // Customer 1 adds product to cart (no userId in request)
        String addCartJson = """
                {
                  "productId": "%s",
                  "quantity": 2
                }
                """.formatted(product.getId());
        MvcResult cartRes = mockMvc.perform(post("/api/cart/add")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content(addCartJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartItems[0].quantity").value(2))
                .andReturn();

        String cartItemId = objectMapper.readTree(cartRes.getResponse().getContentAsString())
                .get("cartItems").get(0).get("cartItemId").asText();

        // Customer 2 cannot modify or remove Customer 1's cart item
        mockMvc.perform(patch("/api/cart/items/" + cartItemId)
                        .header("Authorization", cust2Token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"quantity\": 5}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/cart/remove/" + cartItemId)
                        .header("Authorization", cust2Token))
                .andExpect(status().isForbidden());

        // Customer 1 updates cart item quantity
        mockMvc.perform(patch("/api/cart/items/" + cartItemId)
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"quantity\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartItems[0].quantity").value(3));
    }

    @Test
    void fullCheckoutSellerFulfillmentDeliveryAndReturnRefundWorkflow() throws Exception {
        // 1. Create address
        String addrJson = """
                {
                  "fullName": "Cust One",
                  "phoneNumber": "7000000003",
                  "addressLine1": "42 Park Ave",
                  "city": "Pune",
                  "state": "MH",
                  "postalCode": "411001",
                  "country": "India",
                  "default": true
                }
                """;
        MvcResult addrRes = mockMvc.perform(post("/api/address")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content(addrJson))
                .andExpect(status().isCreated())
                .andReturn();
        String addressId = objectMapper.readTree(addrRes.getResponse().getContentAsString())
                .get("addressId").asText();

        // 2. Add 2 units to cart
        mockMvc.perform(post("/api/cart/add")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"productId\":\"" + product.getId() + "\",\"quantity\":2}"))
                .andExpect(status().isOk());

        // 3. Checkout
        MvcResult orderRes = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"addressId\":\"" + addressId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderStatus").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(399.98))
                .andExpect(jsonPath("$.orderItems[0].sellerId").isNotEmpty())
                .andExpect(jsonPath("$.orderItems[0].orderStatus").value("PENDING"))
                .andReturn();

        String orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString())
                .get("orderId").asText();

        // Stock reduced from 10 to 8
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStock()).isEqualTo(8);

        // 4. Seller sees the order in GET /api/seller/orders
        mockMvc.perform(get("/api/seller/orders")
                        .header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].orderId").value(orderId));

        // 5. Customer cannot request return before DELIVERED
        mockMvc.perform(post("/api/orders/" + orderId + "/return")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"reason\":\"Defective product received\"}"))
                .andExpect(status().isBadRequest());

        // 6. Seller updates order status to DELIVERED -> parent order becomes DELIVERED
        mockMvc.perform(patch("/api/seller/orders/" + orderId + "/status")
                        .header("Authorization", sellerToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"orderStatus\":\"DELIVERED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("DELIVERED"));

        // 7. Customer submits return/refund request
        MvcResult retRes = mockMvc.perform(post("/api/orders/" + orderId + "/return")
                        .header("Authorization", cust1Token)
                        .contentType(APPLICATION_JSON)
                        .content("{\"reason\":\"Left earcup is not working\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String returnId = objectMapper.readTree(retRes.getResponse().getContentAsString())
                .get("returnId").asText();

        // 8. Admin lists and approves + marks REFUNDED
        mockMvc.perform(get("/api/admin/returns?status=PENDING")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(patch("/api/admin/returns/" + returnId)
                        .header("Authorization", adminToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"status\":\"REFUNDED\",\"decisionNote\":\"Approved and refunded\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        // Order status is RETURNED, paymentStatus is REFUNDED, stock restored back to 10
        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("RETURNED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));

        assertThat(productRepository.findById(product.getId()).orElseThrow().getStock()).isEqualTo(10);
    }
}
