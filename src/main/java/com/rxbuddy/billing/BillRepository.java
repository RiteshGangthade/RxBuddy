package com.rxbuddy.billing;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface BillRepository extends JpaRepository<Bill, Long> {

    Page<Bill> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    Page<Bill> findByTenantIdAndBillDateBetweenOrderByBillDateDesc(
            Long tenantId, LocalDate start, LocalDate end, Pageable pageable);

    Page<Bill> findByTenantIdAndStatusOrderByCreatedAtDesc(
            Long tenantId, String status, Pageable pageable);

    Page<Bill> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(
            Long tenantId, Long customerId, Pageable pageable);

    List<Bill> findByTenantIdAndIsDraftTrueOrderByCreatedAtDesc(Long tenantId);

    List<Bill> findTop10ByTenantIdAndCustomerIdAndIsDraftFalseOrderByCreatedAtDesc(
            Long tenantId, Long customerId);

    @Query("SELECT DISTINCT b FROM Bill b " +
            "LEFT JOIN FETCH b.items " +
            "WHERE b.id = :id AND b.tenantId = :tenantId")
    Optional<Bill> findByIdWithItems(@Param("id") Long id, @Param("tenantId") Long tenantId);

    @Query("SELECT DISTINCT b FROM Bill b " +
            "LEFT JOIN FETCH b.payments " +
            "WHERE b.id = :id AND b.tenantId = :tenantId")
    Optional<Bill> findByIdWithPayments(@Param("id") Long id, @Param("tenantId") Long tenantId);

    @EntityGraph(attributePaths = {"items", "payments"})
    @Query("SELECT b FROM Bill b WHERE b.id = :id AND b.tenantId = :tenantId")
    Optional<Bill> findByIdWithItemsAndPayments(
            @Param("id") Long id, @Param("tenantId") Long tenantId);

    @Query("SELECT COUNT(b) FROM Bill b " +
            "WHERE b.tenantId = :tenantId AND b.billDate = :today AND b.isDraft = false")
    long countTodayBills(@Param("tenantId") Long tenantId, @Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Bill b " +
            "WHERE b.tenantId = :tenantId AND b.billDate = :today AND b.isDraft = false")
    BigDecimal sumTodayTotalAmount(@Param("tenantId") Long tenantId, @Param("today") LocalDate today);

    @Query("SELECT COALESCE(SUM(b.paidAmount), 0) FROM Bill b " +
            "WHERE b.tenantId = :tenantId AND b.billDate = :today AND b.isDraft = false")
    BigDecimal sumTodayPaidAmount(@Param("tenantId") Long tenantId, @Param("today") LocalDate today);
}
