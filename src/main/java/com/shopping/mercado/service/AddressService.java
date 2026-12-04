package com.shopping.mercado.service;

import com.shopping.mercado.dto.address.AddressRequest;
import com.shopping.mercado.dto.address.AddressResponse;
import com.shopping.mercado.entity.Address;
import com.shopping.mercado.entity.User;
import com.shopping.mercado.repository.AddressRepository;
import com.shopping.mercado.repository.OrderRepository;
import com.shopping.mercado.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public List<AddressResponse> getMyAddresses(UUID userId) {
        return addressRepository.findAllByUserUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AddressResponse getAddressById(UUID addressId, UUID userId) {
        Address address = getOwnedAddress(addressId, userId);
        return toResponse(address);
    }

    @Transactional
    public AddressResponse createAddress(UUID userId, AddressRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        List<Address> existingAddresses = addressRepository.findAllByUserUserId(userId);
        boolean shouldBeDefault = request.isDefault() || existingAddresses.isEmpty();

        if (shouldBeDefault) {
            clearDefaultAddress(userId);
        }

        Address address = new Address();
        address.setUser(user);
        applyRequest(address, request);
        address.setDefault(shouldBeDefault);

        Address saved = addressRepository.save(address);
        return toResponse(saved);
    }

    @Transactional
    public AddressResponse updateAddress(UUID addressId, UUID userId, AddressRequest request) {
        Address address = getOwnedAddress(addressId, userId);

        if (request.isDefault() && !address.isDefault()) {
            clearDefaultAddress(userId);
        }

        applyRequest(address, request);
        address.setDefault(request.isDefault());

        Address saved = addressRepository.save(address);
        return toResponse(saved);
    }

    @Transactional
    public AddressResponse setDefaultAddress(UUID addressId, UUID userId) {
        Address address = getOwnedAddress(addressId, userId);
        clearDefaultAddress(userId);
        address.setDefault(true);
        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(UUID addressId, UUID userId) {
        Address address = getOwnedAddress(addressId, userId);
        if (orderRepository.existsByShippingAddress_AddressId(addressId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Address cannot be deleted because it is associated with existing orders");
        }
        addressRepository.delete(address);
    }

    private Address getOwnedAddress(UUID addressId, UUID userId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found: " + addressId));
        if (!address.getUser().getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this address");
        }
        return address;
    }

    private void clearDefaultAddress(UUID userId) {
        addressRepository.findByUserUserIdAndIsDefaultTrue(userId).ifPresent(prev -> {
            prev.setDefault(false);
            addressRepository.save(prev);
        });
    }

    private void applyRequest(Address address, AddressRequest request) {
        address.setFullName(request.getFullName().trim());
        address.setPhoneNumber(request.getPhoneNumber().trim());
        address.setAddressLine1(request.getAddressLine1().trim());
        address.setAddressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null);
        address.setCity(request.getCity().trim());
        address.setState(request.getState().trim());
        address.setPostalCode(request.getPostalCode().trim());
        address.setCountry(request.getCountry().trim());
    }

    private AddressResponse toResponse(Address address) {
        return AddressResponse.builder()
                .addressId(address.getAddressId())
                .fullName(address.getFullName())
                .phoneNumber(address.getPhoneNumber())
                .addressLine1(address.getAddressLine1())
                .addressLine2(address.getAddressLine2())
                .city(address.getCity())
                .state(address.getState())
                .postalCode(address.getPostalCode())
                .country(address.getCountry())
                .isDefault(address.isDefault())
                .build();
    }
}
