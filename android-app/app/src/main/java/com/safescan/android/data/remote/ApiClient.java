
package com.safescan.android.data.remote;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import com.safescan.android.BuildConfig;
import com.safescan.android.data.model.ApiModels.*;
import com.safescan.android.security.SecureTokenStorage;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Authenticator;
import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import okhttp3.logging.HttpLoggingInterceptor;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String TAG = "SafeScanNet";
    private static final String HTTP_TAG = "SafeScanHttp";

    private static volatile ApiClient instance;

    private final SafeScanApiService apiService;
    private final SafeScanApiService refreshApiService;
    private final SecureTokenStorage tokenStorage;

    private ApiClient(Context context) {

        Context appContext = context.getApplicationContext();

        tokenStorage = new SecureTokenStorage(appContext);

        String baseUrl = BuildConfig.API_BASE_URL;

        Log.i(TAG, "Initializing SafeScan API client");
        Log.i(TAG, "API base URL: " + baseUrl);
        Log.i(TAG, "Debug build: " + BuildConfig.DEBUG);

        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalStateException("API_BASE_URL is empty");
        }

        if (!baseUrl.endsWith("/")) {
            throw new IllegalStateException(
                    "Retrofit API_BASE_URL must end with /"
            );
        }

        HttpLoggingInterceptor loggingInterceptor =
                new HttpLoggingInterceptor(message -> {

                    if (BuildConfig.DEBUG) {
                        Log.d(HTTP_TAG, message);
                    }
                });

        loggingInterceptor.redactHeader("Authorization");
        loggingInterceptor.redactHeader("Cookie");
        loggingInterceptor.setLevel(
                BuildConfig.DEBUG
                        ? HttpLoggingInterceptor.Level.BASIC
                        : HttpLoggingInterceptor.Level.NONE
        );

        // Logs the destination and connection failures without logging
        // passwords, request bodies, or authentication tokens.
        okhttp3.Interceptor networkDiagnosticInterceptor = chain -> {

            Request request = chain.request();

            String url = request.url().toString();

            Log.i(
                    TAG,
                    "Sending " + request.method() + " request to " + url
            );

            long startTime = System.currentTimeMillis();

            try {

                Response response = chain.proceed(request);

                long duration =
                        System.currentTimeMillis() - startTime;

                Log.i(
                        TAG,
                        "HTTP " + response.code()
                                + " received in " + duration + " ms"
                );

                return response;

            } catch (IOException exception) {

                long duration =
                        System.currentTimeMillis() - startTime;

                Log.e(
                        TAG,
                        "Network request failed after "
                                + duration + " ms: "
                                + exception.getClass().getSimpleName()
                                + ": " + exception.getMessage()
                );

                throw exception;
            }
        };

        // Separate client for refresh requests.
        ConnectionPool connectionPool = new ConnectionPool(5, 30, TimeUnit.SECONDS);

        OkHttpClient refreshClient =
                new OkHttpClient.Builder()
                        .connectTimeout(10, TimeUnit.SECONDS)
                        .readTimeout(20, TimeUnit.SECONDS)
                        .writeTimeout(20, TimeUnit.SECONDS)
                        .callTimeout(30, TimeUnit.SECONDS)
                        .connectionPool(connectionPool)
                        .retryOnConnectionFailure(true)
                        .addInterceptor(networkDiagnosticInterceptor)
                        .addInterceptor(loggingInterceptor)
                        .build();

        Retrofit refreshRetrofit =
                new Retrofit.Builder()
                        .baseUrl(baseUrl)
                        .client(refreshClient)
                        .addConverterFactory(
                                GsonConverterFactory.create()
                        )
                        .build();

        refreshApiService =
                refreshRetrofit.create(SafeScanApiService.class);

        // Main API client.
        OkHttpClient mainClient =
                new OkHttpClient.Builder()
                        .connectTimeout(10, TimeUnit.SECONDS)
                        .readTimeout(25, TimeUnit.SECONDS)
                        .writeTimeout(25, TimeUnit.SECONDS)
                        .callTimeout(40, TimeUnit.SECONDS)
                        .connectionPool(connectionPool)
                        .retryOnConnectionFailure(true)

                        // Attach JWT only to protected API endpoints.
                        .addInterceptor(chain -> {

                            Request original = chain.request();

                            String path =
                                    original.url().encodedPath();

                            if (isPublicAuthEndpoint(path)) {
                                return chain.proceed(original);
                            }

                            String accessToken =
                                    tokenStorage.getAccessToken();

                            if (accessToken != null
                                    && !accessToken.trim().isEmpty()) {

                                Request authenticated =
                                        original.newBuilder()
                                                .header(
                                                        "Authorization",
                                                        "Bearer " + accessToken
                                                )
                                                .build();

                                return chain.proceed(authenticated);
                            }

                            return chain.proceed(original);
                        })

                        .authenticator(new TokenAuthenticator())

                        .addInterceptor(networkDiagnosticInterceptor)
                        .addInterceptor(loggingInterceptor)

                        .build();

        Retrofit retrofit =
                new Retrofit.Builder()
                        .baseUrl(baseUrl)
                        .client(mainClient)
                        .addConverterFactory(
                                GsonConverterFactory.create()
                        )
                        .build();

        apiService =
                retrofit.create(SafeScanApiService.class);

        Log.i(TAG, "SafeScan API client initialized");
    }

    private boolean isPublicAuthEndpoint(String path) {

        return path.contains("/auth/login")
                || path.contains("/auth/register")
                || path.contains("/auth/verify-otp")
                || path.contains("/auth/resend-otp")
                || path.contains("/auth/refresh")
                || path.contains("/auth/forgot-password")
                || path.contains("/auth/reset-password");
    }

    public static ApiClient getInstance(Context context) {

        if (instance == null) {

            synchronized (ApiClient.class) {

                if (instance == null) {

                    instance = new ApiClient(
                            context.getApplicationContext()
                    );
                }
            }
        }

        return instance;
    }

    public SafeScanApiService getApiService() {
        return apiService;
    }

    public SecureTokenStorage getTokenStorage() {
        return tokenStorage;
    }

    private class TokenAuthenticator implements Authenticator {

        @Override
        public Request authenticate(
                Route route,
                Response response
        ) throws IOException {

            // Avoid infinite authentication loops.
            if (responseCount(response) >= 2) {
                return null;
            }

            String refreshToken =
                    tokenStorage.getRefreshToken();

            if (refreshToken == null
                    || refreshToken.trim().isEmpty()) {

                return null;
            }

            synchronized (ApiClient.this) {

                String currentAccessToken =
                        tokenStorage.getAccessToken();

                String requestAuthorization =
                        response.request().header("Authorization");

                // Another request may already have refreshed the token.
                if (currentAccessToken != null
                        && requestAuthorization != null
                        && !requestAuthorization.equals(
                                "Bearer " + currentAccessToken
                        )) {

                    return response.request()
                            .newBuilder()
                            .header(
                                    "Authorization",
                                    "Bearer " + currentAccessToken
                            )
                            .build();
                }

                try {

                    retrofit2.Response<ApiResponse<AuthTokenResponse>>
                            refreshResponse =
                            refreshApiService.refresh(
                                    new RefreshTokenRequest(
                                            refreshToken,
                                            Build.MODEL
                                    )
                            ).execute();

                    if (refreshResponse.isSuccessful()
                            && refreshResponse.body() != null
                            && refreshResponse.body().success
                            && refreshResponse.body().data != null) {

                        AuthTokenResponse tokens =
                                refreshResponse.body().data;

                        tokenStorage.saveTokens(
                                tokens.accessToken,
                                tokens.refreshToken
                        );

                        return response.request()
                                .newBuilder()
                                .header(
                                        "Authorization",
                                        "Bearer " + tokens.accessToken
                                )
                                .build();
                    }

                } catch (Exception exception) {

                    Log.e(
                            TAG,
                            "Token refresh failed: "
                                    + exception.getClass().getSimpleName()
                    );

                }

                tokenStorage.clearSession();

                return null;
            }
        }

        private int responseCount(Response response) {

            int count = 1;

            while ((response = response.priorResponse()) != null) {
                count++;
            }

            return count;
        }
    }
}
