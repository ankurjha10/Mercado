package com.shopping.mercado.service;

import com.shopping.mercado.dto.user.ChangePasswordRequest;
import com.shopping.mercado.dto.user.UpdateProfileRequest;
import com.shopping.mercado.dto.user.UserProfileResponse;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserProfileResponse getProfile(UUID userId) {
        User user = getUser(userId);
        return toProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = getUser(userId);
        String email = request.getEmail().trim();
        String phone = request.getPhoneNumber().trim();

        if (userRepository.existsByEmailAndUserIdNot(email, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        }
        if (userRepository.existsByPhoneNumberAndUserIdNot(phone, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number is already in use");
        }

        if (request.getName() != null) {
            user.setName(request.getName().trim());
        }
        user.setEmail(email);
        user.setPhoneNumber(phone);

        return toProfileResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void deactivateAccount(UUID userId) {
        User user = getUser(userId);
        user.setActive(false);
        userRepository.save(user);
    }

    private User getUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private UserProfileResponse toProfileResponse(User user) {
        return UserProfileResponse.builder()
                .userId(user.getUserId())
                .name(user.getName())
                .username(user.getUsername())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .isActive(user.isActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
