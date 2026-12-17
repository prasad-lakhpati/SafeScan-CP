package com.safescan.backend.integration;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;
import com.safescan.backend.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.mail.host") // Only activate if a mail host is configured
public class EmailOtpProvider implements OtpProvider {

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;

    @Override
    public void sendOtp(User user, String otpCode, OtpChannel channel, OtpPurpose purpose) {
        if (channel != OtpChannel.EMAIL) {
            log.warn("EmailOtpProvider invoked for non-email channel: {}", channel);
            return;
        }
        
        String target = user.getEmail();

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(target);
            message.setSubject("Your SafeScan Verification Code");
            
            String content = buildEmailContent(otpCode, purpose);
            message.setText(content);
            
            mailSender.send(message);
            
            log.info("Successfully sent OTP email to '{}' for purpose {}", target, purpose);
            
            // Dev logging fallback just in case testing locally
            if (appProperties.getOtp().isDevLogOtp()) {
                log.info("[DEV-ONLY OTP] Sent via Email. code={}", otpCode);
            }
        } catch (Exception ex) {
            log.error("Failed to send OTP email to '{}'. Error: {}", target, ex.getMessage());
            // Intentionally not throwing an exception here so it doesn't crash the Auth flow
            // or expose SMTP provider errors to the client API response.
        }
    }
    
    private String buildEmailContent(String otpCode, OtpPurpose purpose) {
        return "Hello,\n\n" +
               "Your OTP for SafeScan (" + formatPurpose(purpose) + ") is: " + otpCode + "\n\n" +
               "This code will expire in " + appProperties.getOtp().getExpirationMinutes() + " minutes.\n" +
               "For your security, do not share this code with anyone.\n\n" +
               "If you did not request this, you can safely ignore this email.\n\n" +
               "Regards,\n" +
               "SafeScan Team";
    }
    
    private String formatPurpose(OtpPurpose purpose) {
        switch (purpose) {
            case REGISTRATION: return "Registration";
            case PASSWORD_RESET: return "Password Reset";
            case LOGIN_VERIFICATION: return "Login";
            default: return "Verification";
        }
    }
}
