package ru.mirea.project.android.net;

import java.io.IOException;
import java.security.GeneralSecurityException;

import com.google.gson.JsonParseException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Retrofit;
import ru.mirea.project.android.model.RefreshRequest;
import ru.mirea.project.android.model.TokenResponseDto;
import ru.mirea.project.android.security.SessionManager;

public final class TokenAuthenticator implements Authenticator {
    private final Object refreshLock = new Object();
    private final SessionManager sessionManager;
    private final BloodDonorApi refreshApi;
    private boolean refreshing;

    public TokenAuthenticator(SessionManager sessionManager, Retrofit refreshRetrofit) {
        this.sessionManager = sessionManager;
        this.refreshApi = refreshRetrofit.create(BloodDonorApi.class);
    }

    @Override
    public Request authenticate(Route route, Response response) {
        if (responseCount(response) >= 2) {
            return null;
        }

        String path = response.request().url().encodedPath();
        if (AuthInterceptor.isPublicAuthPath(path)) {
            return null;
        }

        String requestAccess = bearerValue(response.request().header(
                AuthInterceptor.AUTHORIZATION_HEADER
        ));
        if (requestAccess == null) {
            return null;
        }

        synchronized (refreshLock) {
            String currentAccess = sessionManager.getAccess();
            if (currentAccess != null && !currentAccess.equals(requestAccess)) {
                return withAccessToken(response.request(), currentAccess);
            }

            if (refreshing) {
                return null;
            }
            refreshing = true;
            try {
                return refreshAndRetry(response.request());
            } finally {
                refreshing = false;
            }
        }
    }

    private Request refreshAndRetry(Request originalRequest) {
        try {
            String refreshToken = sessionManager.getRefreshToken();
            if (refreshToken == null || refreshToken.isEmpty()) {
                sessionManager.onRefreshFailed();
                return null;
            }

            retrofit2.Response<TokenResponseDto> refreshResponse =
                    refreshApi.refresh(new RefreshRequest(refreshToken)).execute();
            if (!refreshResponse.isSuccessful()) {
                if (refreshResponse.errorBody() != null) {
                    refreshResponse.errorBody().close();
                }
                sessionManager.onRefreshFailed();
                return null;
            }

            TokenResponseDto tokens = refreshResponse.body();
            if (tokens == null || isEmpty(tokens.accessToken) || isEmpty(tokens.refreshToken)) {
                sessionManager.onRefreshFailed();
                return null;
            }

            sessionManager.setSession(tokens, sessionManager.getCurrentUser());
            return withAccessToken(originalRequest, tokens.accessToken);
        } catch (IOException | GeneralSecurityException | JsonParseException
                 | IllegalStateException | IllegalArgumentException exception) {
            sessionManager.onRefreshFailed();
            return null;
        }
    }

    private static Request withAccessToken(Request request, String accessToken) {
        return request.newBuilder()
                .header(AuthInterceptor.AUTHORIZATION_HEADER, "Bearer " + accessToken)
                .build();
    }

    private static String bearerValue(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        return authorization.substring("Bearer ".length());
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    private static int responseCount(Response response) {
        int count = 1;
        for (Response prior = response.priorResponse(); prior != null; prior = prior.priorResponse()) {
            count++;
        }
        return count;
    }
}
