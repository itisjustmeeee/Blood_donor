package ru.mirea.project.android.net;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import ru.mirea.project.android.security.SessionManager;

public final class AuthInterceptor implements Interceptor {
    static final String AUTHORIZATION_HEADER = "Authorization";

    private final SessionManager sessionManager;

    public AuthInterceptor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        String path = request.url().encodedPath();
        if (isPublicAuthPath(path)) {
            return chain.proceed(request);
        }

        String accessToken = sessionManager.getAccess();
        if (accessToken == null || accessToken.isEmpty()
                || request.header(AUTHORIZATION_HEADER) != null) {
            return chain.proceed(request);
        }

        return chain.proceed(request.newBuilder()
                .header(AUTHORIZATION_HEADER, "Bearer " + accessToken)
                .build());
    }

    static boolean isPublicAuthPath(String path) {
        return path.endsWith("/auth/login") || path.endsWith("/auth/refresh");
    }
}
