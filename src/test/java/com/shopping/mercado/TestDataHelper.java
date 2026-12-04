package com.shopping.mercado;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.repository.*;
import com.shopping.mercado.security.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Component
public class TestDataHelper {

    @Autowired private ReturnRequestRepository returnRequestRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private CartRepository cartRepository;
    @Autowired private WishlistRepository wishlistRepository;
    @Autowired private ProductReviewRepository productReviewRepository;
    @Autowired private ProductImageRepository productImageRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private SellerRepository sellerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private BCryptPasswordEncoder passwordEncoder;
    @Autowired private AuthUtil authUtil;
    @Autowired private ObjectMapper objectMapper;

    public void cleanDatabase() {
        returnRequestRepository.deleteAll();
        orderRepository.deleteAll();
        cartItemRepository.deleteAll();
        cartRepository.deleteAll();
        wishlistRepository.deleteAll();
        productReviewRepository.deleteAll();
        productImageRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        addressRepository.deleteAll();
        sellerRepository.deleteAll();
        userRepository.deleteAll();
    }

    public User createUser(String username, String email, String phone, UserRole role) {
        User user = User.builder()
                .name(username + " Name")
                .username(username)
                .email(email)
                .phoneNumber(phone)
                .password(passwordEncoder.encode("Password123!"))
                .role(role)
                .isActive(true)
                .build();
        return userRepository.save(user);
    }

    public String tokenFor(User user) {
        return "Bearer " + authUtil.generateAccessToken(user);
    }

    public String registerAndLogin(MockMvc mockMvc, String username, String email, String phone, UserRole role) throws Exception {
        String registerJson = """
                {
                  "name": "%s Name",
                  "username": "%s",
                  "email": "%s",
                  "password": "Password123!",
                  "phoneNumber": "%s",
                  "role": "%s"
                }
                """.formatted(username, username, email, phone, role.name());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated());

        String loginJson = """
                {
                  "identifier": "%s",
                  "password": "Password123!"
                }
                """.formatted(username);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode node = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return "Bearer " + node.get("token").asText();
    }
}
