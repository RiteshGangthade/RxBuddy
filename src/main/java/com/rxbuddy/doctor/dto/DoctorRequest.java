package com.rxbuddy.doctor.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorRequest {

    @NotBlank(message = "Doctor name is required")
    private String name;

    @NotBlank(message = "Phone number is required")
    private String phone;

    private String email;

    private String specialization;

    private String clinicName;

    private String registrationNumber;

    private String addressLine;

    private String city;

    private String state;

    private String pincode;

    @Builder.Default
    private String commissionType = "PERCENTAGE";

    private BigDecimal commissionValue;
}
