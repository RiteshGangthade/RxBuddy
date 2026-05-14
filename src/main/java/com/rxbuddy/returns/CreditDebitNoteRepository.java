package com.rxbuddy.returns;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CreditDebitNoteRepository extends JpaRepository<CreditDebitNote, Long> {

    Page<CreditDebitNote> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    Page<CreditDebitNote> findByTenantIdAndNoteType(Long tenantId, String noteType, Pageable pageable);
}
