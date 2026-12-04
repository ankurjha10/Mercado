package com.shopping.mercado.service;

import com.shopping.mercado.dto.product.*;
import com.shopping.mercado.entity.ProductImages;
import com.shopping.mercado.entity.Seller;
import com.shopping.mercado.repository.*;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.shopping.mercado.entity.Category;
import com.shopping.mercado.entity.Product;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SellerRepository sellerRepository;
    private final CartItemRepository cartItemRepository;
    private final CloudinaryService cloudinaryService;
    private final ProductImageRepository productImageRepository;

    private static final String PRODUCT_NOT_FOUND = "Product not found with id: ";

    private ProductListResponse toListResponse(Product p) {
        ProductListResponse res = new ProductListResponse();
        res.productId = p.getId();
        res.productName = p.getName();
        res.productPrice = p.getPrice();
        res.productCategory = p.getCategory().getCategoryName();

        return res;
    }

    private ProductDetailResponse toDetailResponse(Product p) {
        ProductDetailResponse res = new ProductDetailResponse();
        res.productId = p.getId();
        res.productName = p.getName();
        res.productDescription = p.getDescription();
        res.productPrice = p.getPrice();
        res.categoryName = p.getCategory().getCategoryName();
        res.productStock = p.getStock();

        return res;
    }

    public List<ProductListResponse> getAllProducts(){
        return productRepository.findAll().stream().map(this::toListResponse).toList();
    }

    public ProductDetailResponse getProductById(UUID id){
        return productRepository.findById(id)
                .stream()
                .findFirst()
                .map(this::toDetailResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + id));
    }

    public ProductDetailResponse getProductByName(String name){
        return productRepository.findProductByName(name)
                .stream()
                .findFirst()
                .map(this::toDetailResponse)
                .orElseThrow(() ->  new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found with name: " + name));
    }

    @Transactional
    public ProductDetailResponse addProduct(@NotNull CreateProductRequest dto, UUID userId) {
        Category category = categoryRepository.findById(dto.getCategoryId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with id: " + dto.getCategoryId()));

        Seller seller = sellerRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Seller not found"));

        if (!seller.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your profile is not approved yet. Wait for approval");
        }

        Product product = new Product();
        product.setName(dto.getProductName());
        product.setDescription(dto.getProductDescription());
        product.setPrice(dto.getProductPrice());
        product.setStock(dto.getProductStock());
        product.setCategory(category);
        product.setSeller(seller);

        Product saved = productRepository.save(product);

        ProductDetailResponse res = new ProductDetailResponse();
        res.productId = saved.getId();
        res.productName = saved.getName();
        res.productDescription = saved.getDescription();
        res.productStock = saved.getStock();
        res.productPrice = saved.getPrice();
        res.categoryName = category.getCategoryName();
        return res;
    }

    @Transactional
    public void deleteProductById(UUID id, UUID sellerId) {
        Product product = productRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + id));

        if (!product.getSeller().getUser().getUserId().equals(sellerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller not found");
        }

        cartItemRepository.deleteByProduct_Id(id);

        productRepository.delete(product);
    }

    @Transactional
    public ProductDetailResponse updateProduct(UUID id, UpdateProductRequest dto, UUID userId) {
        Product product = productRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + id));

        if (!product.getSeller().getUser().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This Product doesn't belong to you");
        }

        if (dto.productName != null)
            product.setName(dto.productName);

        if (dto.productDescription != null)
            product.setDescription(dto.productDescription);

        if (dto.productStock != null)
            product.setStock(dto.productStock);

        if (dto.productPrice != null)
            product.setPrice(dto.productPrice);

        if (dto.categoryId != null) {
            Category category = categoryRepository.findById(dto.categoryId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Category not found with id: " + dto.categoryId));
            product.setCategory(category);
        }

        return toDetailResponse(product);
    }

    public UploadImageResponse addProductImages(Product product, List<MultipartFile> files) throws IOException {

        UploadImageResponse response = null;

        for(int i = 0; i < files.size(); i++) {

            MultipartFile file = files.get(i);

            Map result = cloudinaryService.upload(file, "mercado/products");

            ProductImages image = ProductImages.builder()
                    .product(product)
                    .imageUrl((String) result.get("secure_url"))
                    .publicId((String) result.get("public_id"))
                    .displayOrder(i)
                    .isPrimary(i == 0)
                    .build();

            ProductImages savedImage = productImageRepository.save(image);

            response = new UploadImageResponse(
                    savedImage.getId(),
                    savedImage.getImageUrl(),
                    savedImage.getDisplayOrder(),
                    savedImage.getIsPrimary()
            );
        }
        return response;
    }
}