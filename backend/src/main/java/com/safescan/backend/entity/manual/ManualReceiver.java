package com.safescan.backend.entity.manual;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "manual_receivers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ManualReceiver {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "upi_id", length = 255)
    private String upiId;

    @Column(name = "upi_name", length = 255)
    private String upiName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "report_count", nullable = false)
    @Builder.Default
    private Integer reportCount = 0;

    @Column(name = "status", length = 40)
    @Builder.Default
    private String status = "PENDING";
}
