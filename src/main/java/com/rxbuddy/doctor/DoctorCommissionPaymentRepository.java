package com.rxbuddy.doctor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorCommissionPaymentRepository extends JpaRepository<DoctorCommissionPayment, Long> {

    List<DoctorCommissionPayment> findByDoctorIdAndTenantIdOrderByCreatedAtDesc(Long doctorId, Long tenantId);
}
