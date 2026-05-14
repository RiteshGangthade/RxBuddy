package com.rxbuddy.doctor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface DoctorCommissionRepository extends JpaRepository<DoctorCommission, Long> {

    Page<DoctorCommission> findByDoctorIdAndTenantIdOrderByCreatedAtDesc(Long doctorId, Long tenantId, Pageable pageable);

    Page<DoctorCommission> findByTenantIdAndStatusOrderByCreatedAtDesc(Long tenantId, String status, Pageable pageable);

    List<DoctorCommission> findByDoctorIdAndTenantIdAndStatusOrderByCreatedAtAsc(Long doctorId, Long tenantId, String status);

    @Query("SELECT COALESCE(SUM(dc.commissionAmount), 0) FROM DoctorCommission dc " +
           "WHERE dc.doctorId = :doctorId AND dc.tenantId = :tenantId AND dc.status = 'PENDING'")
    BigDecimal sumPendingCommissionByDoctor(@Param("doctorId") Long doctorId,
                                            @Param("tenantId") Long tenantId);

    @Query("SELECT COALESCE(SUM(dc.commissionAmount), 0) FROM DoctorCommission dc " +
           "WHERE dc.tenantId = :tenantId AND dc.status = 'PENDING'")
    BigDecimal sumPendingCommissionByTenant(@Param("tenantId") Long tenantId);
}
