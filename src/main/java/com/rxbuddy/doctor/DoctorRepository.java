package com.rxbuddy.doctor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Page<Doctor> findByTenantIdAndDeletedAtIsNull(Long tenantId, Pageable pageable);

    List<Doctor> findByTenantIdAndIsActiveTrueAndDeletedAtIsNull(Long tenantId);

    Optional<Doctor> findByIdAndTenantIdAndDeletedAtIsNull(Long id, Long tenantId);

    Optional<Doctor> findByTenantIdAndPhoneHash(Long tenantId, String phoneHash);

    @Query("SELECT d FROM Doctor d WHERE d.tenantId = :tenantId AND d.deletedAt IS NULL " +
           "AND LOWER(d.name) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Doctor> searchByName(@Param("tenantId") Long tenantId,
                              @Param("query") String query,
                              Pageable pageable);
}
