package ru.mirea.project.android.net;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Response;
import ru.mirea.project.android.util.CorrelationId;

public final class CorrelationIdInterceptor implements Interceptor {
    @Override
    public Response intercept(Chain chain) throws IOException {
        return chain.proceed(chain.request().newBuilder()
                .header("X-Correlation-ID", CorrelationId.newId())
                .build());
    }
}
