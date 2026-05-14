package com.rxbuddy.compliance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConsentRequest {

    @NotBlank(message = "Data subject type is required")
    private String dataSubjectType;

    @NotNull(message = "Data subject ID is required")
    private Long dataSubjectId;

    @NotBlank(message = "Purpose is required")
    private String purpose;

    @NotNull(message = "Consent given flag is required")
    private Boolean consentGiven;

    private String method;
}
