package com.rxbuddy.customer;

import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.encryption.EncryptionService;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.customer.dto.CustomerRequest;
import com.rxbuddy.customer.dto.CustomerResponse;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final TenantRepository tenantRepository;
    private final EncryptionService encryptionService;

    public PageResponse<CustomerResponse> getAll(Long tenantId, Pageable pageable) {
        Page<Customer> page = customerRepository.findByTenantIdAndDeletedAtIsNull(tenantId, pageable);
        return decryptCustomerPage(page, tenantId);
    }

    public PageResponse<CustomerResponse> search(Long tenantId, String query, Pageable pageable) {
        // Search by name (LIKE) OR exact phone match (via hash)
        String phoneHash = encryptionService.hash(query.trim());
        Page<Customer> page = customerRepository.searchByNameOrPhone(tenantId, query, phoneHash, pageable);
        return decryptCustomerPage(page, tenantId);
    }

    public CustomerResponse getById(Long id, Long tenantId) {
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        String encryptionKey = getEncryptionKey(tenantId);
        return decryptCustomer(customer, encryptionKey);
    }

    public CustomerResponse getByPhone(Long tenantId, String phone) {
        String phoneHash = encryptionService.hash(phone);
        Customer customer = customerRepository.findByTenantIdAndPhoneHash(tenantId, phoneHash)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "phone", phone));
        String encryptionKey = getEncryptionKey(tenantId);
        return decryptCustomer(customer, encryptionKey);
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request, Long tenantId) {
        String encryptionKey = getEncryptionKey(tenantId);
        String phoneHash = encryptionService.hash(request.getPhone());

        // Check for duplicate phone within tenant
        customerRepository.findByTenantIdAndPhoneHash(tenantId, phoneHash)
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("phone", request.getPhone());
                });

        Customer customer = Customer.builder()
                .name(request.getName())
                .phone(encryptionService.encrypt(request.getPhone(), encryptionKey))
                .phoneHash(phoneHash)
                .email(encryptionService.encrypt(request.getEmail(), encryptionKey))
                .addressLine(encryptionService.encrypt(request.getAddressLine(), encryptionKey))
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .dob(request.getDob())
                .gender(request.getGender())
                .customerType(request.getCustomerType() != null ? request.getCustomerType() : "REGULAR")
                .allergies(request.getAllergies())
                .notes(request.getNotes())
                .isActive(true)
                .build();
        customer.setTenantId(tenantId);

        customer = customerRepository.save(customer);
        return decryptCustomer(customer, encryptionKey);
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request, Long tenantId) {
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));

        String encryptionKey = getEncryptionKey(tenantId);
        String newPhoneHash = encryptionService.hash(request.getPhone());

        // Check for duplicate phone (excluding current customer)
        customerRepository.findByTenantIdAndPhoneHash(tenantId, newPhoneHash)
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new DuplicateResourceException("phone", request.getPhone());
                    }
                });

        customer.setName(request.getName());
        customer.setPhone(encryptionService.encrypt(request.getPhone(), encryptionKey));
        customer.setPhoneHash(newPhoneHash);
        customer.setEmail(encryptionService.encrypt(request.getEmail(), encryptionKey));
        customer.setAddressLine(encryptionService.encrypt(request.getAddressLine(), encryptionKey));
        customer.setCity(request.getCity());
        customer.setState(request.getState());
        customer.setPincode(request.getPincode());
        customer.setDob(request.getDob());
        customer.setGender(request.getGender());
        customer.setCustomerType(request.getCustomerType() != null ? request.getCustomerType() : customer.getCustomerType());
        customer.setAllergies(request.getAllergies());
        customer.setNotes(request.getNotes());

        customer = customerRepository.save(customer);
        return decryptCustomer(customer, encryptionKey);
    }

    @Transactional
    public void delete(Long id, Long tenantId, Long userId) {
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        customer.softDelete(userId);
        customerRepository.save(customer);
    }

    // --- Private helpers ---

    private String getEncryptionKey(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", tenantId));
        return tenant.getEncryptionKey();
    }

    private CustomerResponse decryptCustomer(Customer customer, String encryptionKey) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .name(customer.getName())
                .phone(encryptionService.decrypt(customer.getPhone(), encryptionKey))
                .email(encryptionService.decrypt(customer.getEmail(), encryptionKey))
                .addressLine(encryptionService.decrypt(customer.getAddressLine(), encryptionKey))
                .city(customer.getCity())
                .state(customer.getState())
                .pincode(customer.getPincode())
                .dob(customer.getDob())
                .gender(customer.getGender())
                .customerType(customer.getCustomerType())
                .allergies(customer.getAllergies())
                .notes(customer.getNotes())
                .isActive(customer.getIsActive())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .build();
    }

    private PageResponse<CustomerResponse> decryptCustomerPage(Page<Customer> page, Long tenantId) {
        String encryptionKey = getEncryptionKey(tenantId);
        List<CustomerResponse> decrypted = page.getContent().stream()
                .map(c -> decryptCustomer(c, encryptionKey))
                .toList();
        return PageResponse.from(page, decrypted);
    }
}
