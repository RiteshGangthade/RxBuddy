package com.rxbuddy.customer.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerRequest {

    @NotBlank(message = "Customer name is required")
    private String name;

    @NotBlank(message = "Phone number is required")
    private String phone;

    private String email;

    private String addressLine;

    private String city;

    private String state;

    private String pincode;

    private LocalDate dob;

    private String gender;

    @Builder.Default
    private String customerType = "REGULAR";

    private String allergies;

    private String notes;
}
