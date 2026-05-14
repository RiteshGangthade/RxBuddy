package com.rxbuddy.store.dto;

import com.rxbuddy.store.Store;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreResponse {

    private Long id;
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
    private Boolean isActive;
    private LocalDateTime createdAt;

    public static StoreResponse fromEntity(Store store) {
        return StoreResponse.builder()
                .id(store.getId())
                .name(store.getName())
                .code(store.getCode())
                .phone(store.getPhone())
                .addressLine(store.getAddressLine())
                .city(store.getCity())
                .state(store.getState())
                .pincode(store.getPincode())
                .drugLicenseNo(store.getDrugLicenseNo())
                .gstin(store.getGstin())
                .isPrimary(store.getIsPrimary())
                .isActive(store.getIsActive())
                .createdAt(store.getCreatedAt())
                .build();
    }
}
