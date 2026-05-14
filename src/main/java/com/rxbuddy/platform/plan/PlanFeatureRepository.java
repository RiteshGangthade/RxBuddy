package com.rxbuddy.platform.plan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Set;

@Repository
public interface PlanFeatureRepository extends JpaRepository<PlanFeature, Long> {

    @Query("SELECT f.code FROM PlanFeature pf JOIN pf.feature f WHERE pf.plan.id = :planId")
    Set<String> findFeatureCodesByPlanId(Long planId);

    void deleteByPlanId(Long planId);
}
