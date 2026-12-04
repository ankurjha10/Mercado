package com.shopping.mercado.controller;

import com.shopping.mercado.dto.product.*;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<Page<ProductListResponse>> getAllProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String categoryName,
            @RequestParam(required = false) UUID sellerId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(productService.getProducts(
                keyword, categoryId, categoryName, sellerId, minPrice, maxPrice, inStock, pageable));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ProductListResponse>> searchProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(productService.getProducts(
                q, categoryId, null, null, minPrice, maxPrice, inStock, pageable));
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<Page<ProductListResponse>> getProductsByCategory(
            @PathVariable UUID categoryId,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(productService.getProductsByCategory(categoryId, pageable));
    }

    @GetMapping("/seller/{sellerId}")
    public ResponseEntity<Page<ProductListResponse>> getProductsBySeller(
            @PathVariable UUID sellerId,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(productService.getProductsBySeller(sellerId, pageable));
    }

    @PostMapping({"", "/add-product"})
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductDetailResponse> addProduct(
            @RequestBody @Valid CreateProductRequest product,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.addProduct(product, userId));
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<ProductDetailResponse> getProductByName(@PathVariable String name) {
        return ResponseEntity.ok(productService.getProductByName(name));
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<ProductDetailResponse> getProductById(@PathVariable UUID id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @DeleteMapping("/id/{id}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Void> deleteProductById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        productService.deleteProductById(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/id/{id}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<ProductDetailResponse> updateProductById(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateProductRequest product,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.ok(productService.updateProduct(id, product, userId));
    }

    @PostMapping("/{productId}/images")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<UploadImageResponse>> uploadProductImages(
            @PathVariable UUID productId,
            @RequestParam("files") List<MultipartFile> files,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.uploadProductImages(productId, files, userId));
    }

    @GetMapping("/{productId}/images")
    public ResponseEntity<List<UploadImageResponse>> getProductImages(@PathVariable UUID productId) {
        return ResponseEntity.ok(productService.getProductImages(productId));
    }

    @DeleteMapping("/{productId}/images/{imageId}")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<Void> deleteProductImage(
            @PathVariable UUID productId,
            @PathVariable UUID imageId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID userId = userPrincipal.getUser().getUserId();
        productService.deleteProductImage(productId, imageId, userId);
        return ResponseEntity.noContent().build();
    }
}
