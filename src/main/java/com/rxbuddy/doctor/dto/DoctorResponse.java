package com.rxbuddy.doctor.dto;

import com.rxbuddy.doctor.Doctor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorResponse {

    private Long id;
    private String name;
    private String phone;
    private String email;
    private String specialization;
    private String clinicName;
    private String registrationNumber;
    private String addressLine;
    private String city;
    private String state;
    private String pincode;
    private String commissionType;
    private BigDecimal commissionValue;
    private Boolean isActive;
    private BigDecimal pendingCommission;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Maps entity fields directly without decryption.
     * Encrypted fields (phone, email, addressLine) will contain ciphertext.
     * Use DoctorService.decryptDoctor() for decrypted responses.
     */
    public static DoctorResponse fromEntity(Doctor doctor) {
        return DoctorResponse.builder()
                .id(doctor.getId())
                .name(doctor.getName())
                .phone(doctor.getPhone())
                .email(doctor.getEmail())
                .specialization(doctor.getSpecialization())
                .clinicName(doctor.getClinicName())
                .registrationNumber(doctor.getRegistrationNumber())
                .addressLine(doctor.getAddressLine())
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
}
