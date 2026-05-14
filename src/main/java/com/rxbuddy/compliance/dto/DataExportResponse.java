package com.rxbuddy.compliance.dto;

import com.rxbuddy.compliance.DataExportRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataExportResponse {

    private Long id;
    private Long tenantId;
    private Long requestedBy;
    private String dataSubjectType;
    private Long dataSubjectId;
    private String status;
    private String filePath;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;

    public static DataExportResponse fromEntity(DataExportRequest request) {
        return DataExportResponse.builder()
                .id(request.getId())
                .tenantId(request.getTenantId())
                .requestedBy(request.getRequestedBy())
                .dataSubjectType(request.getDataSubjectType())
                .dataSubjectId(request.getDataSubjectId())
                .status(request.getStatus())
                .filePath(request.getFilePath())
                .completedAt(request.getCompletedAt())
                .createdAt(request.getCreatedAt())
                .build();
    }
}
