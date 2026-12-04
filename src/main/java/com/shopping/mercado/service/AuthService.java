package com.shopping.mercado.service;

import com.shopping.mercado.dto.auth.LoginRequest;
import com.shopping.mercado.dto.auth.LoginResponse;
import com.shopping.mercado.dto.auth.RegisterRequest;
import com.shopping.mercado.dto.auth.RegisterResponse;
import com.shopping.mercado.entity.Seller;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.UserPrincipal;
import com.shopping.mercado.entity.enums.UserRole;
import com.shopping.mercado.repository.SellerRepository;
import com.shopping.mercado.repository.UserRepository;
import com.shopping.mercado.security.AuthUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final SellerRepository sellerRepository;
    private final AuthUtil authUtil;
    private final AuthenticationManager authManager;
    private final BCryptPasswordEncoder passwordEncoder;

    @Transactional
    public RegisterResponse register(RegisterRequest signUpRequest) {
        String username = signUpRequest.getUsername().trim();
        String email = signUpRequest.getEmail().trim();
        String phoneNumber = signUpRequest.getPhoneNumber().trim();

        UserRole requestedRole = signUpRequest.getRole() != null ? signUpRequest.getRole() : UserRole.CUSTOMER;
        if (requestedRole == UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Self-registration as ADMIN is not allowed");
        }

        if (userRepository.existsByEmailOrPhoneNumber(email, phoneNumber)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists with this email or phone number");
        }

        if (userRepository.findByUsername(username) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        User newUser = User.builder()
                .name(signUpRequest.getName())
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(signUpRequest.getPassword()))
                .phoneNumber(phoneNumber)
                .role(requestedRole)
                .isActive(true)
                .build();

        User savedUser = userRepository.save(newUser);

        if (savedUser.getRole() == UserRole.SELLER) {
            Seller seller = Seller.builder()
                    .user(savedUser)
                    .storeName("Store-" + savedUser.getUsername())
                    .storeDescription("Add Store Description")
                    .storeLogoUrl("https://via.placeholder.com/150")
                    .phoneNumber(savedUser.getPhoneNumber())
                    .isVerified(false)
                    .build();
            sellerRepository.save(seller);
        }

        RegisterResponse res = new RegisterResponse();
        res.setId(savedUser.getUserId());
        res.setName(savedUser.getName());
        res.setUsername(savedUser.getUsername());
        res.setEmail(savedUser.getEmail());
        res.setPhoneNumber(savedUser.getPhoneNumber());
        res.setRole(savedUser.getRole());

        return res;
    }

    public LoginResponse login(LoginRequest loginRequest) {
        Authentication authentication = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getIdentifier().trim(),
                        loginRequest.getPassword()
                )
        );

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userPrincipal.getUser();
        String token = authUtil.generateAccessToken(user);

        return new LoginResponse(token, user.getUserId());
    }
}
