package com.shopping.mercado.service;

import com.shopping.mercado.dto.product.*;
import com.shopping.mercado.entity.Category;
import com.shopping.mercado.entity.Product;
import com.shopping.mercado.entity.ProductImages;
import com.shopping.mercado.entity.Seller;
import com.shopping.mercado.repository.*;
import com.shopping.mercado.util.ProductSpecification;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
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
    private final ProductReviewRepository productReviewRepository;
    private final WishlistRepository wishlistRepository;

    private static final String PRODUCT_NOT_FOUND = "Product not found with id: ";

    private String resolvePrimaryImageUrl(Product p) {
        if (p.getImage() == null || p.getImage().isEmpty()) {
            return null;
        }
        return p.getImage().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .map(ProductImages::getImageUrl)
                .findFirst()
                .orElse(p.getImage().get(0).getImageUrl());
    }

    private UploadImageResponse toImageResponse(ProductImages img) {
        return new UploadImageResponse(
                img.getId(),
                img.getImageUrl(),
                img.getDisplayOrder(),
                img.getIsPrimary()
        );
    }

    public ProductListResponse toListResponse(Product p) {
        ProductListResponse res = new ProductListResponse();
        res.productId = p.getId();
        res.productName = p.getName();
        res.productPrice = p.getPrice();
        res.productCategory = p.getCategory().getCategoryName();
        res.productImage = resolvePrimaryImageUrl(p);
        res.productStock = p.getStock();
        if (p.getSeller() != null) {
            res.sellerId = p.getSeller().getSellerId();
            res.storeName = p.getSeller().getStoreName();
        }
        Double avg = productReviewRepository.findAverageRatingByProductId(p.getId());
        res.averageRating = avg != null ? Math.round(avg * 100.0) / 100.0 : 0.0;
        res.reviewCount = productReviewRepository.countByProduct_Id(p.getId());
        return res;
    }

    private ProductDetailResponse toDetailResponse(Product p) {
        ProductDetailResponse res = new ProductDetailResponse();
        res.productId = p.getId();
        res.productName = p.getName();
        res.productDescription = p.getDescription();
        res.productPrice = p.getPrice();
        res.categoryId = p.getCategory().getCategoryId();
        res.categoryName = p.getCategory().getCategoryName();
        res.productStock = p.getStock();
        res.productImage = resolvePrimaryImageUrl(p);
        res.images = p.getImage() == null ? List.of() : p.getImage().stream()
                .sorted(Comparator.comparing(img -> img.getDisplayOrder() != null ? img.getDisplayOrder() : 0))
                .map(this::toImageResponse)
                .toList();
        if (p.getSeller() != null) {
            res.sellerId = p.getSeller().getSellerId();
            res.storeName = p.getSeller().getStoreName();
        }
        Double avg = productReviewRepository.findAverageRatingByProductId(p.getId());
        res.averageRating = avg != null ? Math.round(avg * 100.0) / 100.0 : 0.0;
        res.reviewCount = productReviewRepository.countByProduct_Id(p.getId());
        return res;
    }

    public Page<ProductListResponse> getProducts(
            String keyword,
            UUID categoryId,
            String categoryName,
            UUID sellerId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStock,
            Pageable pageable) {
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "minPrice cannot be greater than maxPrice");
        }
        Specification<Product> spec = ProductSpecification.withFilters(
                keyword, categoryId, categoryName, sellerId, minPrice, maxPrice, inStock);
        return productRepository.findAll(spec, pageable).map(this::toListResponse);
    }

    public Page<ProductListResponse> getProductsByCategory(UUID categoryId, Pageable pageable) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with id: " + categoryId);
        }
        return productRepository.findByCategory_CategoryId(categoryId, pageable).map(this::toListResponse);
    }

    public Page<ProductListResponse> getProductsBySeller(UUID sellerId, Pageable pageable) {
        if (!sellerRepository.existsById(sellerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found with id: " + sellerId);
        }
        return productRepository.findBySeller_SellerId(sellerId, pageable).map(this::toListResponse);
    }

    public Page<ProductListResponse> getProductsBySellerUser(UUID userId, Pageable pageable) {
        Seller seller = sellerRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found"));
        return productRepository.findBySeller_SellerId(seller.getSellerId(), pageable).map(this::toListResponse);
    }

    @Cacheable(value = "products", key = "#id", condition = "#id != null")
    @Transactional
    public ProductDetailResponse getProductById(UUID id) {
        return productRepository.findById(id)
                .map(this::toDetailResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + id));
    }

    @Transactional
    public ProductDetailResponse getProductByName(String name) {
        return productRepository.findProductByName(name)
                .map(this::toDetailResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found with name: " + name));
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductDetailResponse addProduct(@NotNull CreateProductRequest dto, UUID userId) {
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Category not found with id: " + dto.getCategoryId()));

        Seller seller = sellerRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found"));

        if (!seller.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your profile is not approved yet. Wait for approval");
        }

        Product product = new Product();
        product.setName(dto.getProductName().trim());
        product.setDescription(dto.getProductDescription());
        product.setPrice(dto.getProductPrice());
        product.setStock(dto.getProductStock());
        product.setCategory(category);
        product.setSeller(seller);

        Product saved = productRepository.save(product);
        return toDetailResponse(saved);
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public void deleteProductById(UUID id, UUID userId) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + id));

        if (!product.getSeller().getUser().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This Product doesn't belong to you");
        }

        cartItemRepository.deleteByProduct_Id(id);
        wishlistRepository.deleteByProduct_Id(id);
        productReviewRepository.deleteByProduct_Id(id);

        if (product.getImage() != null) {
            for (ProductImages img : product.getImage()) {
                try {
                    cloudinaryService.delete(img.getPublicId());
                } catch (IOException ignored) {
                    // Best-effort remote image cleanup
                }
            }
        }

        productRepository.delete(product);
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductDetailResponse updateProduct(UUID id, UpdateProductRequest dto, UUID userId) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + id));

        if (!product.getSeller().getUser().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This Product doesn't belong to you");
        }

        if (dto.productName != null && !dto.productName.isBlank()) {
            product.setName(dto.productName.trim());
        }

        if (dto.productDescription != null) {
            product.setDescription(dto.productDescription);
        }

        if (dto.productStock != null) {
            product.setStock(dto.productStock);
        }

        if (dto.productPrice != null) {
            product.setPrice(dto.productPrice);
        }

        if (dto.categoryId != null) {
            Category category = categoryRepository.findById(dto.categoryId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Category not found with id: " + dto.categoryId));
            product.setCategory(category);
        }

        Product saved = productRepository.save(product);
        return toDetailResponse(saved);
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public List<UploadImageResponse> uploadProductImages(UUID productId, List<MultipartFile> files, UUID userId) {
        if (files == null || files.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one image file is required");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + productId));

        if (!product.getSeller().getUser().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This Product doesn't belong to you");
        }

        List<ProductImages> existingImages = productImageRepository.findByProduct_IdOrderByDisplayOrderAsc(productId);
        boolean hasPrimary = existingImages.stream().anyMatch(img -> Boolean.TRUE.equals(img.getIsPrimary()));
        int nextOrder = existingImages.size();

        List<UploadImageResponse> responses = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            if (file == null || file.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file cannot be empty");
            }

            try {
                Map<?, ?> result = cloudinaryService.upload(file, "mercado/products");
                boolean isPrimary = !hasPrimary && i == 0;

                ProductImages image = ProductImages.builder()
                        .product(product)
                        .imageUrl((String) result.get("secure_url"))
                        .publicId((String) result.get("public_id"))
                        .displayOrder(nextOrder + i)
                        .isPrimary(isPrimary)
                        .build();

                ProductImages savedImage = productImageRepository.save(image);
                if (isPrimary) {
                    hasPrimary = true;
                }
                responses.add(toImageResponse(savedImage));
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Failed to upload image: " + e.getMessage());
            }
        }
        return responses;
    }

    public List<UploadImageResponse> getProductImages(UUID productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + productId);
        }
        return productImageRepository.findByProduct_IdOrderByDisplayOrderAsc(productId)
                .stream()
                .map(this::toImageResponse)
                .toList();
    }

    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public void deleteProductImage(UUID productId, UUID imageId, UUID userId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PRODUCT_NOT_FOUND + productId));

        if (!product.getSeller().getUser().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This Product doesn't belong to you");
        }

        ProductImages image = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found with id: " + imageId));

        if (!image.getProduct().getId().equals(productId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image does not belong to the specified product");
        }

        boolean wasPrimary = Boolean.TRUE.equals(image.getIsPrimary());
        try {
            cloudinaryService.delete(image.getPublicId());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to delete image from storage: " + e.getMessage());
        }

        product.getImage().remove(image);
        productImageRepository.delete(image);

        if (wasPrimary) {
            productImageRepository.findByProduct_IdOrderByDisplayOrderAsc(productId)
                    .stream()
                    .findFirst()
                    .ifPresent(next -> {
                        next.setIsPrimary(true);
                        productImageRepository.save(next);
                    });
        }
    }
}
