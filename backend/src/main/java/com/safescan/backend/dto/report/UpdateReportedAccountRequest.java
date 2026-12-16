package com.safescan.backend.dto.report;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateReportedAccountRequest {

    @Size(max = 150)
    private String nickname;

    @Size(max = 2000)
    private String notes;
}
