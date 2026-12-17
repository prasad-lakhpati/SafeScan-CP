package com.safescan.backend.integration;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;
import com.safescan.backend.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.mail.host", matchIfMissing = true, havingValue = "false") 
public class LoggingOtpProvider implements OtpProvider {

    private final AppProperties appProperties;

    @Override
    public void sendOtp(User user, String otpCode, OtpChannel channel, OtpPurpose purpose) {
        String target = channel == OtpChannel.EMAIL ? user.getEmail() : user.getMobileNumber();
        if (appProperties.getOtp().isDevLogOtp()) {
            log.info("[DEV-ONLY OTP] purpose={}, channel={}, target={}, otp={}",
                    purpose, channel, target, otpCode);
        } else {
            log.info("OTP generated for purpose={}, channel={} (external SMS/email provider not yet configured)",
                    purpose, channel);
        }
    }
}
