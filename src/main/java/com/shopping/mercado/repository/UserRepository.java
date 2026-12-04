package com.shopping.mercado.repository;

import com.shopping.mercado.entity.User;
import com.shopping.mercado.entity.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    User findByUsername(String username);
    boolean existsByEmailOrPhoneNumber(String email, String phoneNumber);
    boolean existsByEmailAndUserIdNot(String email, UUID userId);
    boolean existsByPhoneNumberAndUserIdNot(String phoneNumber, UUID userId);

    Page<User> findByRole(UserRole role, Pageable pageable);
    Page<User> findByIsActive(boolean isActive, Pageable pageable);
    Page<User> findByRoleAndIsActive(UserRole role, boolean isActive, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.username = :identifier OR u.email = :identifier OR u.phoneNumber = :identifier")
    Optional<User> findByIdentifier(@Param("identifier") String identifier);
}
