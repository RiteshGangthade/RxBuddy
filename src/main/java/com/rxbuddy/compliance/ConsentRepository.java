package com.rxbuddy.compliance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConsentRepository extends JpaRepository<ConsentRecord, Long> {

    List<ConsentRecord> findByTenantIdAndDataSubjectTypeAndDataSubjectId(
            Long tenantId, String dataSubjectType, Long dataSubjectId);

    Page<ConsentRecord> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    Optional<ConsentRecord> findByTenantIdAndDataSubjectTypeAndDataSubjectIdAndPurposeAndWithdrawnDateIsNull(
            Long tenantId, String dataSubjectType, Long dataSubjectId, String purpose);
}
