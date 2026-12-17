package com.safescan.backend.integration;

import com.safescan.backend.entity.User;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;

public interface OtpProvider {
    void sendOtp(User user, String otpCode, OtpChannel channel, OtpPurpose purpose);
}
