package com.rxbuddy.compliance;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "data_export_requests", indexes = {
    @Index(name = "idx_export_tenant", columnList = "tenant_id"),
    @Index(name = "idx_export_status", columnList = "status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataExportRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "requested_by", nullable = false)
    private Long requestedBy;

    @Column(name = "data_subject_type", nullable = false, length = 20)
    private String dataSubjectType;

    @Column(name = "data_subject_id", nullable = false)
    private Long dataSubjectId;

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING";

    @Column(name = "file_path", columnDefinition = "TEXT")
    private String filePath;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = "PENDING";
        }
    }
}
