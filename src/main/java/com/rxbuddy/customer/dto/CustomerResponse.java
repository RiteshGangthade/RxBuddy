package com.rxbuddy.customer.dto;

import com.rxbuddy.customer.Customer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerResponse {

    private Long id;
    private String name;
    private String phone;
    private String email;
    private String addressLine;
    private String city;
    private String state;
    private String pincode;
    private LocalDate dob;
    private String gender;
    private String customerType;
    private String allergies;
    private String notes;
    private Boolean isActive;
    private BigDecimal walletBalance; // populated in Phase 5 (Loyalty)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Maps entity fields directly without decryption.
     * Encrypted fields (phone, email, addressLine) will contain ciphertext.
     * Use CustomerService.decryptCustomer() for decrypted responses.
     */
    public static CustomerResponse fromEntity(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .name(customer.getName())
                .phone(customer.getPhone())
                .email(customer.getEmail())
                .addressLine(customer.getAddressLine())
                .city(customer.getCity())
                .state(customer.getState())
                .pincode(customer.getPincode())
                .dob(customer.getDob())
                .gender(customer.getGender())
                .customerType(customer.getCustomerType())
                .allergies(customer.getAllergies())
                .notes(customer.getNotes())
                .isActive(customer.getIsActive())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .build();
    }
}
