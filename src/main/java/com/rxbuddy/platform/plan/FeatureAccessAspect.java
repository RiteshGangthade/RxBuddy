package com.rxbuddy.platform.plan;

import com.rxbuddy.common.exception.FeatureNotAvailableException;
import com.rxbuddy.common.security.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FeatureAccessAspect {

    private final FeatureAccessService featureAccessService;

    @Before("@annotation(requiresFeature)")
    public void checkFeatureAccess(RequiresFeature requiresFeature) {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) return; // Super admin bypass

        String featureCode = requiresFeature.value();
        if (!featureAccessService.hasFeature(tenantId, featureCode)) {
            throw new FeatureNotAvailableException(featureCode);
        }
    }
}
