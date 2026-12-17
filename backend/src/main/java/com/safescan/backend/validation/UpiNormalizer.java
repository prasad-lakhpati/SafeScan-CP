package com.safescan.backend.validation;

import com.safescan.backend.exception.BadRequestException;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class UpiNormalizer {

    private static final Pattern UPI_ID_PATTERN =
            Pattern.compile("^[a-z0-9._-]{2,256}@[a-z0-9.-]{2,64}$");

    private static final Pattern MOBILE_DIGITS_PATTERN =
            Pattern.compile("^\\+?[0-9]{10,15}$");

    private UpiNormalizer() {
    }

    public static String normalizeUpiId(String rawUpiId) {
        if (rawUpiId == null) {
            throw new BadRequestException("INVALID_UPI_ID", "UPI ID is required");
        }
        String normalized = rawUpiId.trim().toLowerCase(Locale.ROOT);
        if (!UPI_ID_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException("INVALID_UPI_ID", "Invalid UPI ID format (expected handle@bank)");
        }
        return normalized;
    }

    public static boolean isValidUpiId(String rawUpiId) {
        if (rawUpiId == null) return false;
        return UPI_ID_PATTERN.matcher(rawUpiId.trim().toLowerCase(Locale.ROOT)).matches();
    }

    public static String normalizeEmail(String email) {
        if (email == null) {
            throw new BadRequestException("INVALID_EMAIL", "Email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeMobile(String mobile) {
        if (mobile == null) {
            throw new BadRequestException("INVALID_MOBILE", "Mobile number is required");
        }
        String cleaned = mobile.trim().replaceAll("[\\s-]", "");
        if (!MOBILE_DIGITS_PATTERN.matcher(cleaned).matches()) {
            throw new BadRequestException("INVALID_MOBILE", "Invalid mobile number format");
        }
        
        // Ensure E.164 format for India (+91) if a 10-digit number is provided without country code
        if (cleaned.length() == 10 && !cleaned.startsWith("+")) {
            cleaned = "+91" + cleaned;
        }
        
        return cleaned;
    }

    public static ParsedUpiUri parseUpiUri(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new BadRequestException("INVALID_QR_CODE", "QR payload is empty");
        }
        String trimmed = rawPayload.trim();
        if (!trimmed.toLowerCase(Locale.ROOT).startsWith("upi://pay")) {
            throw new BadRequestException("NON_UPI_QR", "QR code is not a valid UPI payment URI");
        }

        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("MALFORMED_UPI_URI", "Malformed UPI payment URI");
        }

        String rawQuery = uri.getRawQuery();
        if (rawQuery == null || rawQuery.isBlank()) {
            throw new BadRequestException("MALFORMED_UPI_URI", "UPI URI is missing query parameters");
        }

        Map<String, String> params = new HashMap<>();
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = decode(pair.substring(0, idx)).toLowerCase(Locale.ROOT);
                String val = decode(pair.substring(idx + 1));
                if (!val.isBlank()) {
                    params.put(key, val);
                }
            }
        }

        String pa = params.get("pa");
        if (pa == null || pa.isBlank()) {
            throw new BadRequestException("MISSING_UPI_ID", "UPI QR code does not contain a receiver UPI ID (pa)");
        }

        String normalizedUpiId = normalizeUpiId(pa);
        BigDecimal amount = null;
        boolean amountFromQr = false;
        if (params.containsKey("am")) {
            try {
                amount = new BigDecimal(params.get("am").trim());
                if (amount.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BadRequestException("INVALID_AMOUNT", "QR amount cannot be negative");
                }
                amountFromQr = true;
            } catch (NumberFormatException e) {
                throw new BadRequestException("INVALID_AMOUNT", "Invalid amount in UPI QR code");
            }
        }

        String currency = params.getOrDefault("cu", "INR").toUpperCase(Locale.ROOT);

        return ParsedUpiUri.builder()
                .upiId(normalizedUpiId)
                .receiverName(params.get("pn"))
                .amount(amount)
                .amountFromQr(amountFromQr)
                .currency(currency)
                .transactionReference(params.get("tr"))
                .merchantCode(params.get("mc"))
                .build();
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    @Value
    @Builder
    public static class ParsedUpiUri {
        String upiId;
        String receiverName;
        BigDecimal amount;
        boolean amountFromQr;
        String currency;
        String transactionReference;
        String merchantCode;
    }
}
