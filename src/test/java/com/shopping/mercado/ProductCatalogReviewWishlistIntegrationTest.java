package com.shopping.mercado;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopping.mercado.entity.Category;
import com.shopping.mercado.entity.Seller;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.repository.CategoryRepository;
import com.shopping.mercado.repository.SellerRepository;
import com.shopping.mercado.service.CloudinaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductCatalogReviewWishlistIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TestDataHelper helper;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private SellerRepository sellerRepository;

    @MockitoBean private CloudinaryService cloudinaryService;

    private String sellerToken;
    private Seller seller;
    private String customerToken;
    private String otherCustomerToken;
    private Category catElectronics;
    private Category catFashion;

    @BeforeEach
    void setUp() throws Exception {
        helper.cleanDatabase();

        User sellerUser = helper.createUser("seller_cat", "sellercat@example.com", "6000000001", UserRole.SELLER);
        sellerToken = helper.tokenFor(sellerUser);
        seller = sellerRepository.save(Seller.builder()
                .user(sellerUser)
                .storeName("CatStore")
                .storeDescription("Catalog store")
                .storeLogoUrl("https://example.com/logo.png")
                .gstNumber("22CCCCC0000C1Z5")
                .phoneNumber("6000000001")
                .isVerified(true)
                .build());

        User cust = helper.createUser("cust_cat", "custcat@example.com", "6000000002", UserRole.CUSTOMER);
        customerToken = helper.tokenFor(cust);

        User cust2 = helper.createUser("cust_cat2", "custcat2@example.com", "6000000003", UserRole.CUSTOMER);
        otherCustomerToken = helper.tokenFor(cust2);

        catElectronics = new Category();
        catElectronics.setCategoryName("Electronics");
        catElectronics.setCategoryDescription("Tech");
        catElectronics = categoryRepository.save(catElectronics);

        catFashion = new Category();
        catFashion.setCategoryName("Fashion");
        catFashion.setCategoryDescription("Apparel");
        catFashion = categoryRepository.save(catFashion);

        when(cloudinaryService.upload(any(), anyString()))
                .thenReturn(Map.of(
                        "secure_url", "https://res.cloudinary.com/demo/image/upload/sample.jpg",
                        "public_id", "mercado/products/sample_123"
                ));
        doNothing().when(cloudinaryService).delete(anyString());
    }

    private String createProduct(String name, String price, int stock, Category category) throws Exception {
        String body = """
                {
                  "productName": "%s",
                  "productDescription": "%s description",
                  "productStock": %d,
                  "productPrice": %s,
                  "categoryId": "%s"
                }
                """.formatted(name, name, stock, price, category.getCategoryId());
        MvcResult res = mockMvc.perform(post("/api/products")
                        .header("Authorization", sellerToken)
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("productId").asText();
    }

    @Test
    void searchFilterSortPaginationAndImageLifecycle() throws Exception {
        String laptopId = createProduct("Gaming Laptop", "1500.00", 5, catElectronics);
        createProduct("Mechanical Keyboard", "120.00", 0, catElectronics);
        createProduct("Cotton Jacket", "80.00", 15, catFashion);

        // Upload product image
        MockMultipartFile file = new MockMultipartFile(
                "files", "laptop.jpg", "image/jpeg", "fake-image-bytes".getBytes());

        MvcResult imgRes = mockMvc.perform(multipart("/api/products/" + laptopId + "/images")
                        .file(file)
                        .header("Authorization", sellerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].isPrimary").value(true))
                .andReturn();
        String imageId = objectMapper.readTree(imgRes.getResponse().getContentAsString())
                .get(0).get("id").asText();

        // Public retrieval of product images & product detail shows primary image
        mockMvc.perform(get("/api/products/" + laptopId + "/images"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/products/id/" + laptopId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productImage").value("https://res.cloudinary.com/demo/image/upload/sample.jpg"));

        // Search & filter & pagination
        mockMvc.perform(get("/api/products/search?q=laptop&inStock=true&minPrice=1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].productName").value("Gaming Laptop"));

        // Sort ascending by price
        mockMvc.perform(get("/api/products?sort=price,asc&page=0&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].productName").value("Cotton Jacket"))
                .andExpect(jsonPath("$.totalElements").value(3));

        // Category & seller listings
        mockMvc.perform(get("/api/products/category/" + catElectronics.getCategoryId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/products/seller/" + seller.getSellerId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/api/seller/products")
                        .header("Authorization", sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        // Delete image
        mockMvc.perform(delete("/api/products/" + laptopId + "/images/" + imageId)
                        .header("Authorization", sellerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void reviewsAndWishlistFlowsWorkWithOwnershipAndValidation() throws Exception {
        String productId = createProduct("Studio Monitor", "350.00", 4, catElectronics);

        // Create review
        MvcResult revRes = mockMvc.perform(post("/api/reviews/product/" + productId)
                        .header("Authorization", customerToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"rating\":5,\"title\":\"Crisp sound\",\"comment\":\"Amazing clarity\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andReturn();
        String reviewId = objectMapper.readTree(revRes.getResponse().getContentAsString())
                .get("reviewId").asText();

        // Duplicate review rejected
        mockMvc.perform(post("/api/reviews/product/" + productId)
                        .header("Authorization", customerToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"rating\":4,\"title\":\"Again\",\"comment\":\"Duplicate\"}"))
                .andExpect(status().isConflict());

        // Another customer cannot edit or delete someone else's review
        mockMvc.perform(put("/api/reviews/" + reviewId)
                        .header("Authorization", otherCustomerToken)
                        .contentType(APPLICATION_JSON)
                        .content("{\"rating\":1,\"title\":\"Hack\",\"comment\":\"Nope\"}"))
                .andExpect(status().isForbidden());

        // Public review summary & product rating summary
        mockMvc.perform(get("/api/reviews/product/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.totalReviews").value(1));

        mockMvc.perform(get("/api/products/id/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.reviewCount").value(1));

        // Wishlist: add, list, move to cart
        mockMvc.perform(post("/api/wishlist/" + productId)
                        .header("Authorization", customerToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/wishlist/" + productId)
                        .header("Authorization", customerToken))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/wishlist")
                        .header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(post("/api/wishlist/" + productId + "/move-to-cart")
                        .header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartItems.length()").value(1));

        mockMvc.perform(get("/api/wishlist")
                        .header("Authorization", customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }
}
