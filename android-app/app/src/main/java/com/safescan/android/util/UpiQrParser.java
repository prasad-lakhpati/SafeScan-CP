package com.safescan.android.util;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class UpiQrParser {

    private static final Pattern UPI_ID_PATTERN =
            Pattern.compile("^[a-z0-9._-]{2,256}@[a-z0-9.-]{2,64}$");

    private UpiQrParser() {
    }

    public static boolean isValidUpiId(String rawUpiId) {
        if (rawUpiId == null) return false;
        return UPI_ID_PATTERN.matcher(rawUpiId.trim().toLowerCase(Locale.ROOT)).matches();
    }

    public static ParsedQrResult parse(String rawPayload) {
        if (rawPayload == null || rawPayload.trim().isEmpty()) {
            return ParsedQrResult.error("QR code is empty.");
        }
        String trimmed = rawPayload.trim();
        if (!trimmed.toLowerCase(Locale.ROOT).startsWith("upi://pay")) {
            return ParsedQrResult.error("This QR code is not a valid UPI payment QR.");
        }

        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            return ParsedQrResult.error("Malformed UPI QR code URI.");
        }

        String rawQuery = uri.getRawQuery();
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            return ParsedQrResult.error("UPI QR code is missing payment parameters.");
        }

        Map<String, String> params = new HashMap<>();
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = decode(pair.substring(0, idx)).toLowerCase(Locale.ROOT);
                String val = decode(pair.substring(idx + 1));
                if (!val.trim().isEmpty()) {
                    params.put(key, val.trim());
                }
            }
        }

        String pa = params.get("pa");
        if (pa == null || pa.isEmpty()) {
            return ParsedQrResult.error("UPI QR code is missing receiver UPI ID (pa).");
        }
        String normalizedUpi = pa.toLowerCase(Locale.ROOT);
        if (!UPI_ID_PATTERN.matcher(normalizedUpi).matches()) {
            return ParsedQrResult.error("Invalid UPI ID format inside QR code.");
        }

        String am = params.get("am");
        if (am != null) {
            try {
                double val = Double.parseDouble(am);
                if (val < 0) {
                    return ParsedQrResult.error("Amount in QR code cannot be negative.");
                }
            } catch (NumberFormatException e) {
                return ParsedQrResult.error("Invalid amount value in QR code.");
            }
        }

        return ParsedQrResult.success(
                normalizedUpi,
                params.get("pn"),
                am,
                params.getOrDefault("cu", "INR").toUpperCase(Locale.ROOT),
                params.get("tr"),
                params.get("mc")
        );
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return value;
        }
    }

    public static final class ParsedQrResult {
        public final boolean valid;
        public final String errorMessage;
        public final String upiId;
        public final String receiverName;
        public final String amount;
        public final String currency;
        public final String transactionReference;
        public final String merchantCode;

        private ParsedQrResult(boolean valid, String errorMessage, String upiId, String receiverName,
                               String amount, String currency, String transactionReference, String merchantCode) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.upiId = upiId;
            this.receiverName = receiverName;
            this.amount = amount;
            this.currency = currency;
            this.transactionReference = transactionReference;
            this.merchantCode = merchantCode;
        }

        public static ParsedQrResult error(String message) {
            return new ParsedQrResult(false, message, null, null, null, null, null, null);
        }

        public static ParsedQrResult success(String upiId, String receiverName, String amount,
                                             String currency, String transactionReference, String merchantCode) {
            return new ParsedQrResult(true, null, upiId, receiverName, amount, currency, transactionReference, merchantCode);
        }
    }
}
