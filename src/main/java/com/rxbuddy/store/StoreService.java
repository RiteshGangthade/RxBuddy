package com.rxbuddy.store;

import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.store.dto.StoreRequest;
import com.rxbuddy.store.dto.StoreResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;

    public List<StoreResponse> getStores(Long tenantId) {
        return storeRepository.findByTenantIdAndIsActiveTrue(tenantId).stream()
                .map(StoreResponse::fromEntity)
                .toList();
    }

    public StoreResponse getById(Long id, Long tenantId) {
        Store store = storeRepository.findById(id)
                .filter(s -> s.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Store", "id", id));
        return StoreResponse.fromEntity(store);
    }

    @Transactional
    public StoreResponse create(StoreRequest request, Long tenantId) {
        if (Boolean.TRUE.equals(request.getIsPrimary())) {
            unsetPreviousPrimary(tenantId);
        }

        Store store = Store.builder()
                .name(request.getName())
                .code(request.getCode())
                .phone(request.getPhone())
                .addressLine(request.getAddressLine())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .drugLicenseNo(request.getDrugLicenseNo())
                .gstin(request.getGstin())
                .isPrimary(Boolean.TRUE.equals(request.getIsPrimary()))
                .isActive(true)
                .build();
        store.setTenantId(tenantId);

        store = storeRepository.save(store);
        return StoreResponse.fromEntity(store);
    }

    @Transactional
    public StoreResponse update(Long id, StoreRequest request, Long tenantId) {
        Store store = storeRepository.findById(id)
                .filter(s -> s.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Store", "id", id));

        if (Boolean.TRUE.equals(request.getIsPrimary()) && !Boolean.TRUE.equals(store.getIsPrimary())) {
            unsetPreviousPrimary(tenantId);
        }

        store.setName(request.getName());
        store.setCode(request.getCode());
        store.setPhone(request.getPhone());
        store.setAddressLine(request.getAddressLine());
        store.setCity(request.getCity());
        store.setState(request.getState());
        store.setPincode(request.getPincode());
        store.setDrugLicenseNo(request.getDrugLicenseNo());
        store.setGstin(request.getGstin());
        if (request.getIsPrimary() != null) {
            store.setIsPrimary(request.getIsPrimary());
        }

        store = storeRepository.save(store);
        return StoreResponse.fromEntity(store);
    }

    @Transactional
    public StoreResponse toggleActive(Long id, Long tenantId) {
        Store store = storeRepository.findById(id)
                .filter(s -> s.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Store", "id", id));

        store.setIsActive(!Boolean.TRUE.equals(store.getIsActive()));
        store = storeRepository.save(store);
        return StoreResponse.fromEntity(store);
    }

    private void unsetPreviousPrimary(Long tenantId) {
        storeRepository.findByTenantIdAndIsPrimaryTrue(tenantId)
                .ifPresent(primary -> {
                    primary.setIsPrimary(false);
                    storeRepository.save(primary);
                });
    }
}
