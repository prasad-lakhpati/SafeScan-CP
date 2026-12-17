package com.safescan.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safescan.backend.enums.OtpChannel;
import com.safescan.backend.enums.OtpPurpose;
import com.safescan.backend.integration.OtpProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.safescan.backend.entity.User;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SafeScanEndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InMemoryOtpCaptor otpCaptor;

    @TestConfiguration
    static class TestOtpConfig {
        @Bean
        @Primary
        InMemoryOtpCaptor inMemoryOtpCaptor() {
            return new InMemoryOtpCaptor();
        }
    }

    static class InMemoryOtpCaptor implements OtpProvider {
        private final Map<String, String> lastOtpByTarget = new ConcurrentHashMap<>();

        @Override
        public void sendOtp(User user, String otpCode, OtpChannel channel, OtpPurpose purpose) {
            String target = channel == OtpChannel.EMAIL ? user.getEmail() : user.getMobileNumber();
            lastOtpByTarget.put(target.toLowerCase(), otpCode);
        }

        String getLastOtp(String target) {
            return lastOtpByTarget.get(target.toLowerCase());
        }
    }

    @Test
    void fullMilestoneFlowAndUserIsolation() throws Exception {
        // 1. Register User A
        String registerA = """
                {
                  "fullName": "Aarav Sharma",
                  "email": "aarav@example.com",
                  "mobileNumber": "+919876543210",
                  "password": "Password@123",
                  "confirmPassword": "Password@123"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verificationRequired").value(true));

        // Duplicate email should fail with 409
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerA))
                .andExpect(status().isConflict());

        // 2. Verify OTP for User A
        String otpA = otpCaptor.getLastOtp("aarav@example.com");
        assertNotNull(otpA);

        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier": "aarav@example.com",
                                  "otp": "%s",
                                  "purpose": "REGISTRATION"
                                }
                                """.formatted(otpA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 3. Login User A
        MvcResult loginResultA = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier": "aarav@example.com",
                                  "password": "Password@123",
                                  "deviceInfo": "Pixel-8"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        JsonNode loginJsonA = objectMapper.readTree(loginResultA.getResponse().getContentAsString());
        String accessTokenA = loginJsonA.at("/data/accessToken").asText();
        String refreshTokenA = loginJsonA.at("/data/refreshToken").asText();

        // Unauthenticated dashboard must be rejected
        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isUnauthorized());

        // 4. Open Dashboard
        mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + accessTokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Aarav Sharma"))
                .andExpect(jsonPath("$.data.totalScans").value(0));

        // 5. Scan valid UPI QR
        MvcResult scanResult = mockMvc.perform(post("/api/v1/scans/qr")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rawQrPayload": "upi://pay?pa=Suspicious.Shop@okaxis&pn=Suspicious%20Shop&am=1499&cu=INR",
                                  "qrSource": "CAMERA_QR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receiver.upiId").value("suspicious.shop@okaxis"))
                .andExpect(jsonPath("$.data.assessmentStatus").value("NOT_ASSESSED"))
                .andExpect(jsonPath("$.data.amount").value(1499))
                .andReturn();

        String receiverId = objectMapper.readTree(scanResult.getResponse().getContentAsString())
                .at("/data/receiver/id").asText();

        // 6. Manual Search
        mockMvc.perform(get("/api/v1/receivers/search")
                        .param("q", "suspicious.shop")
                        .header("Authorization", "Bearer " + accessTokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].upiId").value("suspicious.shop@okaxis"));

        // 7. Submit Report & Save to Personal List
        MvcResult reportResult = mockMvc.perform(post("/api/v1/reports")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "upiId": "suspicious.shop@okaxis",
                                  "receiverName": "Suspicious Shop",
                                  "reportCategory": "SCAM",
                                  "description": "Requested advance payment and blocked contact.",
                                  "amountInvolved": 1499,
                                  "saveToPersonalList": true,
                                  "personalNickname": "Fake Electronics Store",
                                  "personalNotes": "Do not pay"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.savedAccountId").isNotEmpty())
                .andReturn();

        String savedAccountIdA = objectMapper.readTree(reportResult.getResponse().getContentAsString())
                .at("/data/savedAccountId").asText();

        // 8. Logout & Login again -> confirm persistence
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessTokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(refreshTokenA)))
                .andExpect(status().isOk());

        // Old refresh token should now fail
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "refreshToken": "%s" }
                                """.formatted(refreshTokenA)))
                .andExpect(status().isUnauthorized());

        MvcResult reloginA = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier": "aarav@example.com",
                                  "password": "Password@123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String newAccessTokenA = objectMapper.readTree(reloginA.getResponse().getContentAsString())
                .at("/data/accessToken").asText();

        mockMvc.perform(get("/api/v1/reported-accounts")
                        .header("Authorization", "Bearer " + newAccessTokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].nickname").value("Fake Electronics Store"));

        // 9. Register & verify User B -> test User Data Isolation
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Priya Verma",
                                  "email": "priya@example.com",
                                  "mobileNumber": "+919998887776",
                                  "password": "Password@123",
                                  "confirmPassword": "Password@123"
                                }
                                """))
                .andExpect(status().isCreated());

        String otpB = otpCaptor.getLastOtp("priya@example.com");
        mockMvc.perform(post("/api/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identifier": "priya@example.com", "otp": "%s" }
                                """.formatted(otpB)))
                .andExpect(status().isOk());

        MvcResult loginB = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "identifier": "priya@example.com", "password": "Password@123" }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String accessTokenB = objectMapper.readTree(loginB.getResponse().getContentAsString())
                .at("/data/accessToken").asText();

        // User B must have empty personal list and cannot access User A's saved account
        mockMvc.perform(get("/api/v1/reported-accounts")
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(0)));

        mockMvc.perform(get("/api/v1/reported-accounts/" + savedAccountIdA)
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/reported-accounts/" + savedAccountIdA)
                        .header("Authorization", "Bearer " + accessTokenB))
                .andExpect(status().isNotFound());

        // 10. User A deletes personal saved account -> global report summary remains intact
        mockMvc.perform(delete("/api/v1/reported-accounts/" + savedAccountIdA)
                        .header("Authorization", "Bearer " + newAccessTokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/receivers/" + receiverId + "/reports/summary")
                        .header("Authorization", "Bearer " + newAccessTokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalReports").value(1));
    }
}
