package com.safescan.backend.integration;

import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;

public interface OtpProvider {
    void sendOtp(String target, String otpCode, OtpChannel channel, OtpPurpose purpose);
}
