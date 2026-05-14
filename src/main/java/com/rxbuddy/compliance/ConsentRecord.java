package com.rxbuddy.compliance;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "consent_records", indexes = {
    @Index(name = "idx_consent_tenant", columnList = "tenant_id"),
    @Index(name = "idx_consent_subject", columnList = "tenant_id, data_subject_type, data_subject_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "data_subject_type", nullable = false, length = 20)
    private String dataSubjectType; // CUSTOMER, DOCTOR, EMPLOYEE

    @Column(name = "data_subject_id", nullable = false)
    private Long dataSubjectId;

    @Column(name = "purpose", nullable = false)
    private String purpose;

    @Column(name = "consent_given", nullable = false)
    private Boolean consentGiven;

    @Column(name = "consent_date", nullable = false)
    private LocalDateTime consentDate;

    @Column(name = "withdrawn_date")
    private LocalDateTime withdrawnDate;

    @Column(name = "method", length = 50)
    private String method;

    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (consentDate == null) {
            consentDate = LocalDateTime.now();
        }
    }
}
