package com.shopping.mercado.controller;

import com.shopping.mercado.dto.user.ChangePasswordRequest;
import com.shopping.mercado.dto.user.UpdateProfileRequest;
import com.shopping.mercado.dto.user.UserProfileResponse;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<UserProfileResponse> getProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(userService.getProfile(userPrincipal.getUser().getUserId()));
    }

    @PutMapping
    public ResponseEntity<UserProfileResponse> updateProfile(
            @RequestBody @Valid UpdateProfileRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(userService.updateProfile(userPrincipal.getUser().getUserId(), request));
    }

    @PatchMapping("/password")
    public ResponseEntity<String> changePassword(
            @RequestBody @Valid ChangePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        userService.changePassword(userPrincipal.getUser().getUserId(), request);
        return ResponseEntity.ok("Password updated successfully");
    }

    @DeleteMapping
    public ResponseEntity<Void> deactivateAccount(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        userService.deactivateAccount(userPrincipal.getUser().getUserId());
        return ResponseEntity.noContent().build();
    }
}
