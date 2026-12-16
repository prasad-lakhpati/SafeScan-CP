package com.safescan.backend.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateReportedAccountRequest {

    @NotBlank(message = "UPI ID is required")
    private String upiId;

    @Size(max = 200)
    private String receiverName;

    @Size(max = 150)
    private String nickname;

    @Size(max = 2000)
    private String notes;
}
