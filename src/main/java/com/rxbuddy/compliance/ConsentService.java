package com.rxbuddy.compliance;

import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.compliance.dto.ConsentRequest;
import com.rxbuddy.compliance.dto.ConsentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConsentService {

    private static final Set<String> VALID_SUBJECT_TYPES = Set.of("CUSTOMER", "DOCTOR", "EMPLOYEE");

    private final ConsentRepository consentRepository;

    @Transactional
    public ConsentResponse recordConsent(ConsentRequest request, Long tenantId, String ipAddress) {
        validateSubjectType(request.getDataSubjectType());

        ConsentRecord record = ConsentRecord.builder()
                .tenantId(tenantId)
                .dataSubjectType(request.getDataSubjectType().toUpperCase())
                .dataSubjectId(request.getDataSubjectId())
                .purpose(request.getPurpose())
                .consentGiven(request.getConsentGiven())
                .consentDate(LocalDateTime.now())
                .method(request.getMethod())
                .ipAddress(ipAddress)
                .build();

        record = consentRepository.save(record);
        log.info("Consent recorded for tenant={} subject={}:{} purpose={}",
                tenantId, request.getDataSubjectType(), request.getDataSubjectId(), request.getPurpose());

        return ConsentResponse.fromEntity(record);
    }

    @Transactional
    public ConsentResponse withdrawConsent(Long tenantId, String dataSubjectType, Long dataSubjectId, String purpose) {
        validateSubjectType(dataSubjectType);

        ConsentRecord record = consentRepository
                .findByTenantIdAndDataSubjectTypeAndDataSubjectIdAndPurposeAndWithdrawnDateIsNull(
                        tenantId, dataSubjectType.toUpperCase(), dataSubjectId, purpose)
                .orElseThrow(() -> new ResourceNotFoundException("ConsentRecord", "purpose", purpose));

        record.setWithdrawnDate(LocalDateTime.now());
        record.setConsentGiven(false);
        record = consentRepository.save(record);

        log.info("Consent withdrawn for tenant={} subject={}:{} purpose={}",
                tenantId, dataSubjectType, dataSubjectId, purpose);

        return ConsentResponse.fromEntity(record);
    }

    @Transactional(readOnly = true)
    public List<ConsentResponse> getConsents(Long tenantId, String dataSubjectType, Long dataSubjectId) {
        validateSubjectType(dataSubjectType);

        return consentRepository
                .findByTenantIdAndDataSubjectTypeAndDataSubjectId(tenantId, dataSubjectType.toUpperCase(), dataSubjectId)
                .stream()
                .map(ConsentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<ConsentResponse> getAllConsents(Long tenantId, Pageable pageable) {
        Page<ConsentRecord> page = consentRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        List<ConsentResponse> content = page.getContent().stream()
                .map(ConsentResponse::fromEntity)
                .collect(Collectors.toList());
        return PageResponse.from(page, content);
    }

    private void validateSubjectType(String type) {
        if (type == null || !VALID_SUBJECT_TYPES.contains(type.toUpperCase())) {
            throw new BadRequestException("Invalid data subject type. Must be one of: " + VALID_SUBJECT_TYPES);
        }
    }
}
