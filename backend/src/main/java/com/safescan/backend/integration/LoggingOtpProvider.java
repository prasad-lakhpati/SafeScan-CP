package com.safescan.backend.integration;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoggingOtpProvider implements OtpProvider {

    private final AppProperties appProperties;

    @Override
    public void sendOtp(String target, String otpCode, OtpChannel channel, OtpPurpose purpose) {
        if (appProperties.getOtp().isDevLogOtp()) {
            log.info("[DEV-ONLY OTP] purpose={}, channel={}, target={}, otp={}",
                    purpose, channel, target, otpCode);
        } else {
            log.info("OTP generated for purpose={}, channel={} (external SMS/email provider not yet configured)",
                    purpose, channel);
        }
    }
}
