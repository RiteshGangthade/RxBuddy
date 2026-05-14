package com.rxbuddy.platform.plan;

import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.platform.plan.dto.FeatureResponse;
import com.rxbuddy.platform.plan.dto.PlanRequest;
import com.rxbuddy.platform.plan.dto.PlanResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanService {

    private final PlanRepository planRepository;
    private final FeatureRepository featureRepository;
    private final PlanFeatureRepository planFeatureRepository;

    @Cacheable(value = "plans")
    @Transactional(readOnly = true)
    public List<PlanResponse> getAll() {
        return planRepository.findByIsActiveTrueOrderByPriceYearlyAsc().stream()
                .map(PlanResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlanResponse getById(Long id) {
        Plan plan = planRepository.findByIdWithFeatures(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", id));
        return PlanResponse.fromEntity(plan);
    }

    @CacheEvict(value = {"plans", "planFeatures"}, allEntries = true)
    @Transactional
    public PlanResponse create(PlanRequest request) {
        if (planRepository.findByCode(request.getCode()).isPresent()) {
            throw new DuplicateResourceException("code", request.getCode());
        }

        Plan plan = Plan.builder()
                .name(request.getName())
                .code(request.getCode())
                .priceMonthly(request.getPriceMonthly())
                .priceYearly(request.getPriceYearly())
                .maxUsers(request.getMaxUsers() != null ? request.getMaxUsers() : 5)
                .maxProducts(request.getMaxProducts() != null ? request.getMaxProducts() : 500)
                .maxCustomers(request.getMaxCustomers() != null ? request.getMaxCustomers() : 1000)
                .maxStores(request.getMaxStores() != null ? request.getMaxStores() : 1)
                .trialDays(request.getTrialDays() != null ? request.getTrialDays() : 30)
                .description(request.getDescription())
                .isActive(true)
                .build();
        plan = planRepository.save(plan);

        // Assign features
        if (request.getFeatureIds() != null && !request.getFeatureIds().isEmpty()) {
            assignFeaturesToPlan(plan, request.getFeatureIds());
        }

        log.info("Created plan: {} (id={})", plan.getName(), plan.getId());

        return getById(plan.getId());
    }

    @CacheEvict(value = {"plans", "planFeatures"}, allEntries = true)
    @Transactional
    public PlanResponse update(Long id, PlanRequest request) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", id));

        // Check code uniqueness if changed
        if (!plan.getCode().equals(request.getCode()) && planRepository.findByCode(request.getCode()).isPresent()) {
            throw new DuplicateResourceException("code", request.getCode());
        }

        plan.setName(request.getName());
        plan.setCode(request.getCode());
        plan.setPriceMonthly(request.getPriceMonthly());
        plan.setPriceYearly(request.getPriceYearly());
        if (request.getMaxUsers() != null) plan.setMaxUsers(request.getMaxUsers());
        if (request.getMaxProducts() != null) plan.setMaxProducts(request.getMaxProducts());
        if (request.getMaxCustomers() != null) plan.setMaxCustomers(request.getMaxCustomers());
        if (request.getMaxStores() != null) plan.setMaxStores(request.getMaxStores());
        if (request.getTrialDays() != null) plan.setTrialDays(request.getTrialDays());
        plan.setDescription(request.getDescription());

        planRepository.save(plan);

        // Update features
        if (request.getFeatureIds() != null) {
            planFeatureRepository.deleteByPlanId(plan.getId());
            planFeatureRepository.flush();
            if (!request.getFeatureIds().isEmpty()) {
                assignFeaturesToPlan(plan, request.getFeatureIds());
            }
        }

        log.info("Updated plan: {} (id={})", plan.getName(), plan.getId());

        return getById(plan.getId());
    }

    @CacheEvict(value = {"plans", "planFeatures"}, allEntries = true)
    @Transactional
    public PlanResponse toggleActive(Long id) {
        Plan plan = planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", id));
        plan.setIsActive(!plan.getIsActive());
        planRepository.save(plan);
        log.info("Toggled plan active status: {} -> {} (id={})", plan.getName(), plan.getIsActive(), plan.getId());
        return getById(plan.getId());
    }

    @Cacheable(value = "features")
    @Transactional(readOnly = true)
    public List<FeatureResponse> getAllFeatures() {
        return featureRepository.findAllByOrderByModuleAscNameAsc().stream()
                .map(FeatureResponse::fromEntity)
                .toList();
    }

    private void assignFeaturesToPlan(Plan plan, List<Long> featureIds) {
        List<Feature> features = featureRepository.findAllById(featureIds);
        Set<PlanFeature> planFeatures = new HashSet<>();
        for (Feature feature : features) {
            PlanFeature pf = PlanFeature.builder()
                    .plan(plan)
                    .feature(feature)
                    .build();
            planFeatures.add(pf);
        }
        planFeatureRepository.saveAll(planFeatures);
    }
}
