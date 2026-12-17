package com.safescan.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConfigurationProperties(prefix = "safescan")
@Getter
@Setter
public class AppProperties {

    private Security security = new Security();
    private Otp otp = new Otp();
    private Ml ml = new Ml();
    private Twilio twilio = new Twilio();

    @Getter
    @Setter
    public static class Twilio {
        private String accountSid;
        private String authToken;
        private String fromNumber;
    }

    @Getter
    @Setter
    public static class Security {
        private Jwt jwt = new Jwt();
        private Cors cors = new Cors();
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long accessExpirationMs = 900_000L;
        private long refreshExpirationMs = 2_592_000_000L;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:8081", "http://192.168.0.135:8081");
    }

    @Getter
    @Setter
    public static class Otp {
        private int expirationMinutes = 10;
        private int maxAttempts = 5;
        private int resendCooldownSeconds = 60;
        private boolean devLogOtp = false;
    }

    @Getter
    @Setter
    public static class Ml {
        private boolean enabled = false;
        private String baseUrl = "";
        private String apiKey = "";
        private int connectTimeoutMs = 3000;
        private int readTimeoutMs = 5000;
    }
}
