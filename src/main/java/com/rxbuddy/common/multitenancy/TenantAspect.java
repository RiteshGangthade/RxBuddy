package com.rxbuddy.common.multitenancy;

import com.rxbuddy.common.entity.TenantBaseEntity;
import com.rxbuddy.common.security.TenantContext;
import jakarta.persistence.PrePersist;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TenantAspect {

    @PrePersist
    public void setTenantId(Object entity) {
        if (entity instanceof TenantBaseEntity tenantEntity) {
            if (tenantEntity.getTenantId() == null) {
                Long tenantId = TenantContext.getTenantId();
                if (tenantId != null) {
                    tenantEntity.setTenantId(tenantId);
                }
            }
        }
    }
}
