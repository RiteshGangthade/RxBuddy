package com.rxbuddy.doctor;

import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.encryption.EncryptionService;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.doctor.dto.CommissionPaymentRequest;
import com.rxbuddy.doctor.dto.CommissionResponse;
import com.rxbuddy.doctor.dto.DoctorRequest;
import com.rxbuddy.doctor.dto.DoctorResponse;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DoctorCommissionRepository commissionRepository;
    private final DoctorCommissionPaymentRepository commissionPaymentRepository;
    private final TenantRepository tenantRepository;
    private final EncryptionService encryptionService;

    public PageResponse<DoctorResponse> getAll(Long tenantId, Pageable pageable) {
        Page<Doctor> page = doctorRepository.findByTenantIdAndDeletedAtIsNull(tenantId, pageable);
        return decryptDoctorPage(page, tenantId);
    }

    public List<DoctorResponse> getActive(Long tenantId) {
        String encryptionKey = getEncryptionKey(tenantId);
        return doctorRepository.findByTenantIdAndIsActiveTrueAndDeletedAtIsNull(tenantId).stream()
                .map(d -> decryptDoctor(d, encryptionKey))
                .toList();
    }

    public DoctorResponse getById(Long id, Long tenantId) {
        Doctor doctor = doctorRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", "id", id));
        String encryptionKey = getEncryptionKey(tenantId);
        DoctorResponse response = decryptDoctor(doctor, encryptionKey);
        response.setPendingCommission(commissionRepository.sumPendingCommissionByDoctor(id, tenantId));
        return response;
    }

    @Transactional
    public DoctorResponse create(DoctorRequest request, Long tenantId) {
        String encryptionKey = getEncryptionKey(tenantId);
        String phoneHash = encryptionService.hash(request.getPhone());

        // Check for duplicate phone within tenant
        doctorRepository.findByTenantIdAndPhoneHash(tenantId, phoneHash)
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("phone", request.getPhone());
                });

        Doctor doctor = Doctor.builder()
                .name(request.getName())
                .phone(encryptionService.encrypt(request.getPhone(), encryptionKey))
                .phoneHash(phoneHash)
                .email(encryptionService.encrypt(request.getEmail(), encryptionKey))
                .specialization(request.getSpecialization())
                .clinicName(request.getClinicName())
                .registrationNumber(request.getRegistrationNumber())
                .addressLine(encryptionService.encrypt(request.getAddressLine(), encryptionKey))
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .commissionType(request.getCommissionType() != null ? request.getCommissionType() : "PERCENTAGE")
                .commissionValue(request.getCommissionValue() != null ? request.getCommissionValue() : BigDecimal.ZERO)
                .isActive(true)
                .build();
        doctor.setTenantId(tenantId);

        doctor = doctorRepository.save(doctor);
        return decryptDoctor(doctor, encryptionKey);
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorRequest request, Long tenantId) {
        Doctor doctor = doctorRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", "id", id));

        String encryptionKey = getEncryptionKey(tenantId);
        String newPhoneHash = encryptionService.hash(request.getPhone());

        // Check for duplicate phone (excluding current doctor)
        doctorRepository.findByTenantIdAndPhoneHash(tenantId, newPhoneHash)
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new DuplicateResourceException("phone", request.getPhone());
                    }
                });

        doctor.setName(request.getName());
        doctor.setPhone(encryptionService.encrypt(request.getPhone(), encryptionKey));
        doctor.setPhoneHash(newPhoneHash);
        doctor.setEmail(encryptionService.encrypt(request.getEmail(), encryptionKey));
        doctor.setSpecialization(request.getSpecialization());
        doctor.setClinicName(request.getClinicName());
        doctor.setRegistrationNumber(request.getRegistrationNumber());
        doctor.setAddressLine(encryptionService.encrypt(request.getAddressLine(), encryptionKey));
        doctor.setCity(request.getCity());
        doctor.setState(request.getState());
        doctor.setPincode(request.getPincode());
        doctor.setCommissionType(request.getCommissionType() != null ? request.getCommissionType() : doctor.getCommissionType());
        doctor.setCommissionValue(request.getCommissionValue() != null ? request.getCommissionValue() : doctor.getCommissionValue());

        doctor = doctorRepository.save(doctor);
        return decryptDoctor(doctor, encryptionKey);
    }

    @Transactional
    public void delete(Long id, Long tenantId, Long userId) {
        Doctor doctor = doctorRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", "id", id));
        doctor.softDelete(userId);
        doctorRepository.save(doctor);
    }

    // --- Commission methods ---

    /**
     * Creates a commission record when a bill is created with a doctorId.
     * Called by BillService during bill creation.
     */
    @Transactional
    public void createCommission(Long doctorId, Long billId, BigDecimal billAmount, Long tenantId) {
        Doctor doctor = doctorRepository.findByIdAndTenantIdAndDeletedAtIsNull(doctorId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", "id", doctorId));

        BigDecimal commissionAmount;
        if ("PERCENTAGE".equals(doctor.getCommissionType())) {
            commissionAmount = billAmount.multiply(doctor.getCommissionValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            // FLAT
            commissionAmount = doctor.getCommissionValue();
        }

        DoctorCommission commission = DoctorCommission.builder()
                .doctorId(doctorId)
                .billId(billId)
                .billAmount(billAmount)
                .commissionType(doctor.getCommissionType())
                .commissionValue(doctor.getCommissionValue())
                .commissionAmount(commissionAmount)
                .status("PENDING")
                .build();
        commission.setTenantId(tenantId);

        commissionRepository.save(commission);
    }

    public PageResponse<CommissionResponse> getCommissions(Long doctorId, Long tenantId, Pageable pageable) {
        // Verify doctor exists
        doctorRepository.findByIdAndTenantIdAndDeletedAtIsNull(doctorId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", "id", doctorId));

        Page<DoctorCommission> page = commissionRepository
                .findByDoctorIdAndTenantIdOrderByCreatedAtDesc(doctorId, tenantId, pageable);
        List<CommissionResponse> content = page.getContent().stream()
                .map(CommissionResponse::fromEntity)
                .toList();
        return PageResponse.from(page, content);
    }

    public PageResponse<CommissionResponse> getPendingCommissions(Long tenantId, Pageable pageable) {
        Page<DoctorCommission> page = commissionRepository
                .findByTenantIdAndStatusOrderByCreatedAtDesc(tenantId, "PENDING", pageable);
        List<CommissionResponse> content = page.getContent().stream()
                .map(CommissionResponse::fromEntity)
                .toList();
        return PageResponse.from(page, content);
    }

    /**
     * Records a payment towards a doctor's pending commissions.
     * Marks pending commissions as PAID in FIFO order up to the payment amount.
     */
    @Transactional
    public void payCommission(Long doctorId, CommissionPaymentRequest request, Long tenantId, Long userId) {
        // Verify doctor exists
        doctorRepository.findByIdAndTenantIdAndDeletedAtIsNull(doctorId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", "id", doctorId));

        BigDecimal totalPending = commissionRepository.sumPendingCommissionByDoctor(doctorId, tenantId);
        if (request.getAmount().compareTo(totalPending) > 0) {
            throw new BadRequestException("Payment amount (" + request.getAmount() +
                    ") exceeds total pending commission (" + totalPending + ")");
        }

        // Create payment record
        DoctorCommissionPayment payment = DoctorCommissionPayment.builder()
                .doctorId(doctorId)
                .tenantId(tenantId)
                .amount(request.getAmount())
                .paymentDate(request.getPaymentDate())
                .paymentMethod(request.getPaymentMethod())
                .referenceNumber(request.getReferenceNumber())
                .notes(request.getNotes())
                .paidBy(userId)
                .build();
        commissionPaymentRepository.save(payment);

        // Mark pending commissions as PAID in FIFO order
        List<DoctorCommission> pendingCommissions = commissionRepository
                .findByDoctorIdAndTenantIdAndStatusOrderByCreatedAtAsc(doctorId, tenantId, "PENDING");

        BigDecimal remaining = request.getAmount();
        for (DoctorCommission commission : pendingCommissions) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

            if (remaining.compareTo(commission.getCommissionAmount()) >= 0) {
                commission.setStatus("PAID");
                commission.setPaidAt(LocalDateTime.now());
                remaining = remaining.subtract(commission.getCommissionAmount());
                commissionRepository.save(commission);
            } else {
                // Partial payment: remaining doesn't cover this commission fully, stop here.
                // Only mark as PAID if fully covered.
                break;
            }
        }
    }

    // --- Private helpers ---

    private String getEncryptionKey(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", tenantId));
        return tenant.getEncryptionKey();
    }

    private DoctorResponse decryptDoctor(Doctor doctor, String encryptionKey) {
        return DoctorResponse.builder()
                .id(doctor.getId())
                .name(doctor.getName())
                .phone(encryptionService.decrypt(doctor.getPhone(), encryptionKey))
                .email(encryptionService.decrypt(doctor.getEmail(), encryptionKey))
                .specialization(doctor.getSpecialization())
                .clinicName(doctor.getClinicName())
                .registrationNumber(doctor.getRegistrationNumber())
                .addressLine(encryptionService.decrypt(doctor.getAddressLine(), encryptionKey))
                .city(doctor.getCity())
                .state(doctor.getState())
                .pincode(doctor.getPincode())
                .commissionType(doctor.getCommissionType())
                .commissionValue(doctor.getCommissionValue())
                .isActive(doctor.getIsActive())
                .createdAt(doctor.getCreatedAt())
                .updatedAt(doctor.getUpdatedAt())
                .build();
    }

    private PageResponse<DoctorResponse> decryptDoctorPage(Page<Doctor> page, Long tenantId) {
        String encryptionKey = getEncryptionKey(tenantId);
        List<DoctorResponse> decrypted = page.getContent().stream()
                .map(d -> decryptDoctor(d, encryptionKey))
                .toList();
        return PageResponse.from(page, decrypted);
    }
}
