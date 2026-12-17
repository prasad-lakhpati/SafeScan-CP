package com.safescan.backend.integration;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.entity.User;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Primary
@RequiredArgsConstructor
@ConditionalOnProperty(name = "safescan.twilio.account-sid")
public class SmsOtpProvider implements OtpProvider {

    private final AppProperties appProperties;
    private final EmailOtpProvider emailOtpProvider;

    @PostConstruct
    public void init() {
        Twilio.init(appProperties.getTwilio().getAccountSid(), appProperties.getTwilio().getAuthToken());
        log.info("Twilio SDK initialized for SMS delivery.");
    }

    @Override
    public void sendOtp(User user, String otpCode, OtpChannel channel, OtpPurpose purpose) {
        // If the requested channel is explicitly EMAIL, just route to email directly.
        if (channel == OtpChannel.EMAIL) {
            emailOtpProvider.sendOtp(user, otpCode, channel, purpose);
            return;
        }

        try {
            String content = "Your SafeScan OTP is " + otpCode + ". Do not share it with anyone.";
            Message message = Message.creator(
                    new PhoneNumber(user.getMobileNumber()),
                    new PhoneNumber(appProperties.getTwilio().getFromNumber()),
                    content
            ).create();

            log.info("Successfully sent SMS OTP to '{}' (SID: {})", user.getMobileNumber(), message.getSid());

            if (appProperties.getOtp().isDevLogOtp()) {
                log.info("[DEV-ONLY OTP] Sent via SMS. code={}", otpCode);
            }
        } catch (Exception ex) {
            log.error("Twilio SMS failed for '{}' (Limit reached or error). Falling back to Email. Error: {}", user.getMobileNumber(), ex.getMessage());
            // Automatic Fallback
            emailOtpProvider.sendOtp(user, otpCode, OtpChannel.EMAIL, purpose);
        }
    }
}
