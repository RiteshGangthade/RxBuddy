package com.rxbuddy.common.multitenancy;

import com.rxbuddy.common.security.StoreContext;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

/**
 * Automatically enables the Hibernate store filter for store-scoped entities
 * when the current user is a Pharmacist, Salesman, or Doctor (non-Admin roles).
 *
 * Admin and Super Admin see all stores — no store filter is applied for them.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class StoreFilterAspect {

    private final EntityManager entityManager;

    @Before("execution(* com.rxbuddy..*.repository..*.*(..))")
    public void enableStoreFilter() {
        if (StoreContext.isStoreScoped()) {
            Long storeId = StoreContext.getStoreId();
            if (storeId != null) {
                Session session = entityManager.unwrap(Session.class);
                if (session.getEnabledFilter("storeFilter") == null) {
                    session.enableFilter("storeFilter").setParameter("storeId", storeId);
                }
            }
        }
    }
}
