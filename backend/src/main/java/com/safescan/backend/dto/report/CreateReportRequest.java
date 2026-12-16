package com.safescan.backend.dto.report;

import com.safescan.backend.enums.ReportCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CreateReportRequest {

    @NotBlank(message = "Receiver UPI ID is required")
    private String upiId;

    @Size(max = 200)
    private String receiverName;

    @NotNull(message = "Report category is required")
    private ReportCategory reportCategory;

    @NotBlank(message = "Description is required")
    @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
    private String description;

    @DecimalMin(value = "0.00", message = "Amount involved cannot be negative")
    private BigDecimal amountInvolved;

    private LocalDate incidentDate;

    @Size(max = 500)
    private String evidenceReference;

    private boolean saveToPersonalList = true;

    @Size(max = 150)
    private String personalNickname;

    @Size(max = 2000)
    private String personalNotes;
}
