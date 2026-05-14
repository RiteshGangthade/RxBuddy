package com.rxbuddy.billing;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BillSequenceRepository extends JpaRepository<BillSequence, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT bs FROM BillSequence bs WHERE bs.tenantId = :tenantId " +
            "AND bs.storeId = :storeId AND bs.financialYear = :financialYear")
    Optional<BillSequence> findByTenantIdAndStoreIdAndFinancialYearForUpdate(
            @Param("tenantId") Long tenantId,
            @Param("storeId") Long storeId,
            @Param("financialYear") String financialYear);

    Optional<BillSequence> findByTenantIdAndStoreIdAndFinancialYear(
            Long tenantId, Long storeId, String financialYear);
}
