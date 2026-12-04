package com.shopping.mercado.controller;

import com.shopping.mercado.dto.address.AddressRequest;
import com.shopping.mercado.dto.address.AddressResponse;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<AddressResponse>> getMyAddresses(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(addressService.getMyAddresses(userPrincipal.getUser().getUserId()));
    }

    @GetMapping("/{addressId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<AddressResponse> getAddressById(
            @PathVariable UUID addressId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(addressService.getAddressById(addressId, userPrincipal.getUser().getUserId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<AddressResponse> createAddress(
            @RequestBody @Valid AddressRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        AddressResponse created = addressService.createAddress(userPrincipal.getUser().getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{addressId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<AddressResponse> updateAddress(
            @PathVariable UUID addressId,
            @RequestBody @Valid AddressRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(addressService.updateAddress(addressId, userPrincipal.getUser().getUserId(), request));
    }

    @PatchMapping("/{addressId}/default")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<AddressResponse> setDefaultAddress(
            @PathVariable UUID addressId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(addressService.setDefaultAddress(addressId, userPrincipal.getUser().getUserId()));
    }

    @DeleteMapping("/{addressId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Void> deleteAddress(
            @PathVariable UUID addressId,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        addressService.deleteAddress(addressId, userPrincipal.getUser().getUserId());
        return ResponseEntity.noContent().build();
    }
}
