package com.rxbuddy.store.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreRequest {

    @NotBlank(message = "Store name is required")
    private String name;

    private String code;

    private String phone;

    private String addressLine;

    private String city;

    private String state;

    private String pincode;

    private String drugLicenseNo;

    private String gstin;

    private Boolean isPrimary;
}
