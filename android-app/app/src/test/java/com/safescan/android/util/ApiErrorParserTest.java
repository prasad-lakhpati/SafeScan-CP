package com.safescan.android.util;

import com.google.gson.JsonSyntaxException;
import com.safescan.android.data.model.ApiModels;

import org.junit.Test;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLHandshakeException;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import retrofit2.Response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ApiErrorParserTest {

    @Test
    public void parseFailure_differentiatesTransportAndParsingErrors() {
        assertTrue(ApiErrorParser.parseFailure(new SocketTimeoutException("timeout"))
                .contains("timed out"));
        assertTrue(ApiErrorParser.parseFailure(new ConnectException("failed to connect"))
                .contains("Connection refused or unreachable"));
        assertTrue(ApiErrorParser.parseFailure(new UnknownHostException("unable to resolve"))
                .contains("Unknown server host"));
        assertTrue(ApiErrorParser.parseFailure(new SSLHandshakeException("cert error"))
                .contains("SSL/TLS handshake error"));
        assertTrue(ApiErrorParser.parseFailure(new JsonSyntaxException("bad json"))
                .contains("JSON parsing error"));
    }

    @Test
    public void parseError_extractsBackendMessageAndFieldErrors() {
        String json401 = "{\"success\":false,\"message\":\"Authentication required\",\"errorCode\":\"UNAUTHORIZED\"}";
        Response<ApiModels.ApiResponse<Void>> res401 = Response.error(
                401, ResponseBody.create(json401, MediaType.get("application/json")));
        assertEquals("Authentication required", ApiErrorParser.parseError(res401));

        String json400 = "{\"success\":false,\"message\":\"Validation failed\",\"fieldErrors\":{\"email\":\"Invalid email format\"}}";
        Response<ApiModels.ApiResponse<Void>> res400 = Response.error(
                400, ResponseBody.create(json400, MediaType.get("application/json")));
        assertEquals("Invalid email format", ApiErrorParser.parseError(res400));

        Response<ApiModels.ApiResponse<Void>> res500 = Response.error(
                500, ResponseBody.create("", MediaType.get("text/plain")));
        assertEquals("Request failed (HTTP 500)", ApiErrorParser.parseError(res500));
    }
}
