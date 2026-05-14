package com.rxbuddy.platform.tenant.dto;

import com.rxbuddy.platform.tenant.Tenant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantResponse {

    private Long id;
    private String name;
    private String ownerName;
    private String phone;
    private String email;
    private String gstin;
    private String drugLicenseNo;
    private String addressLine;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private String logoPath;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Enriched fields
    private String subscriptionStatus;
    private String planName;
    private Long storeCount;

    public static TenantResponse fromEntity(Tenant tenant) {
        return TenantResponse.builder()
                .id(tenant.getId())
                .name(tenant.getName())
                .ownerName(tenant.getOwnerName())
                .phone(tenant.getPhone())
                .email(tenant.getEmail())
                .gstin(tenant.getGstin())
                .drugLicenseNo(tenant.getDrugLicenseNo())
                .addressLine(tenant.getAddressLine())
                .city(tenant.getCity())
                .state(tenant.getState())
                .pincode(tenant.getPincode())
                .country(tenant.getCountry())
                .logoPath(tenant.getLogoPath())
                .isActive(tenant.getIsActive())
                .createdAt(tenant.getCreatedAt())
                .updatedAt(tenant.getUpdatedAt())
                .build();
    }
}
