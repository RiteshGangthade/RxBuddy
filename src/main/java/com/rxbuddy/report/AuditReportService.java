package com.rxbuddy.report;

import com.rxbuddy.common.audit.AuditLog;
import com.rxbuddy.common.audit.AuditLogRepository;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.report.dto.AuditLogResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditReportService {

    private final AuditLogRepository auditLogRepository;

    public PageResponse<AuditLogResponse> getAuditLogs(Long tenantId, String entityType, Pageable pageable) {
        Page<AuditLog> page;

        if (entityType != null && !entityType.isBlank()) {
            page = auditLogRepository.findByTenantIdAndEntityTypeOrderByCreatedAtDesc(
                    tenantId, entityType, pageable);
        } else {
            page = auditLogRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        }

        List<AuditLogResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return PageResponse.from(page, content);
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .tenantId(log.getTenantId())
                .userId(log.getUserId())
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .oldValues(log.getOldValues())
                .newValues(log.getNewValues())
                .ipAddress(log.getIpAddress())
                .userAgent(log.getUserAgent())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
