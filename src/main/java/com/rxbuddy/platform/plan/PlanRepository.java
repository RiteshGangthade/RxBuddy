package com.rxbuddy.platform.plan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlanRepository extends JpaRepository<Plan, Long> {

    @Query("SELECT DISTINCT p FROM Plan p LEFT JOIN FETCH p.planFeatures pf LEFT JOIN FETCH pf.feature WHERE p.isActive = true ORDER BY p.priceYearly ASC")
    List<Plan> findByIsActiveTrueOrderByPriceYearlyAsc();

    Optional<Plan> findByCode(String code);

    @Query("SELECT p FROM Plan p LEFT JOIN FETCH p.planFeatures pf LEFT JOIN FETCH pf.feature WHERE p.id = :id")
    Optional<Plan> findByIdWithFeatures(Long id);
}
