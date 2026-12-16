package com.safescan.android.util;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.stream.MalformedJsonException;
import com.safescan.android.data.model.ApiModels;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

import retrofit2.Response;

public final class ApiErrorParser {

    private static final Gson GSON = new Gson();

    private ApiErrorParser() {
    }

    public static String parseError(Response<?> response) {
        if (response == null) {
            return "Network error. Please try again.";
        }
        try {
            if (response.errorBody() != null) {
                String raw = response.errorBody().string();
                ApiModels.ApiResponse<?> parsed = GSON.fromJson(raw, ApiModels.ApiResponse.class);
                if (parsed != null) {
                    if (parsed.fieldErrors != null && !parsed.fieldErrors.isEmpty()) {
                        return parsed.fieldErrors.values().iterator().next();
                    }
                    if (parsed.message != null && !parsed.message.isEmpty()) {
                        return parsed.message;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "Request failed (HTTP " + response.code() + ")";
    }

    /**
     * Classifies transport, TLS, and payload-parsing failures into clear user-facing messages
     * without conflating them with HTTP 4xx/5xx responses.
     */
    public static String parseFailure(Throwable t) {
        if (t == null) {
            return "Network error. Please try again.";
        }
        Throwable root = rootCauseOf(t);
        if (root instanceof SocketTimeoutException) {
            return "Connection timed out. Please check that the server is reachable and try again.";
        }
        if (root instanceof ConnectException) {
            return "Connection refused or unreachable server. Verify the backend is running on the same Wi-Fi.";
        }
        if (root instanceof UnknownHostException) {
            return "Unknown server host. Check the configured API base URL and Wi-Fi connection.";
        }
        if (root instanceof SSLException) {
            return "SSL/TLS handshake error: " + safeMessage(root);
        }
        if (root instanceof JsonParseException || root instanceof MalformedJsonException) {
            return "Invalid response format from server (JSON parsing error).";
        }
        return "Network error (" + root.getClass().getSimpleName() + "): " + safeMessage(root);
    }

    private static Throwable rootCauseOf(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        return cur;
    }

    private static String safeMessage(Throwable t) {
        String msg = t.getMessage();
        return (msg == null || msg.trim().isEmpty()) ? t.getClass().getSimpleName() : msg;
    }
}
