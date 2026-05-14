package com.rxbuddy.compliance.dto;

import com.rxbuddy.compliance.ConsentRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsentResponse {

    private Long id;
    private Long tenantId;
    private String dataSubjectType;
    private Long dataSubjectId;
    private String purpose;
    private Boolean consentGiven;
    private LocalDateTime consentDate;
    private LocalDateTime withdrawnDate;
    private String method;
    private String ipAddress;
    private LocalDateTime createdAt;

    public static ConsentResponse fromEntity(ConsentRecord record) {
        return ConsentResponse.builder()
                .id(record.getId())
                .tenantId(record.getTenantId())
                .dataSubjectType(record.getDataSubjectType())
                .dataSubjectId(record.getDataSubjectId())
                .purpose(record.getPurpose())
                .consentGiven(record.getConsentGiven())
                .consentDate(record.getConsentDate())
                .withdrawnDate(record.getWithdrawnDate())
                .method(record.getMethod())
                .ipAddress(record.getIpAddress())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
