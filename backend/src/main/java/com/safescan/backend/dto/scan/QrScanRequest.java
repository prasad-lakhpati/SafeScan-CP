package com.safescan.backend.dto.scan;

import com.safescan.backend.enums.QrSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QrScanRequest {

    @NotBlank(message = "QR payload is required")
    private String rawQrPayload;

    @NotNull(message = "QR source is required")
    private QrSource qrSource;
}
