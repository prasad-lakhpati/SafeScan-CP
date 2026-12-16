package com.safescan.backend.dto.auth;

import com.safescan.backend.enums.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ResendOtpRequest {

    @NotBlank(message = "Email or mobile identifier is required")
    private String identifier;

    private OtpPurpose purpose = OtpPurpose.REGISTRATION;
}
