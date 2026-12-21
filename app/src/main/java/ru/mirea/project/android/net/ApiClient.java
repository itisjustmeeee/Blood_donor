package ru.mirea.project.android.net;

import android.content.Context;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.mirea.project.android.BuildConfig;
import ru.mirea.project.android.security.SessionManager;

public final class ApiClient {
    private static volatile ApiClient instance;

    private final SessionManager sessionManager;
    private final BloodDonorApi api;

    private ApiClient(Context context) {
        Context appContext = context.getApplicationContext();
        sessionManager = SessionManager.getInstance(appContext);

        GsonConverterFactory gsonConverter = GsonConverterFactory.create();
        OkHttpClient refreshClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(new CorrelationIdInterceptor())
                .build();

        Retrofit refreshRetrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(refreshClient)
                .addConverterFactory(gsonConverter)
                .build();

        OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(new CorrelationIdInterceptor())
                .addInterceptor(new AuthInterceptor(sessionManager))
                .authenticator(new TokenAuthenticator(sessionManager, refreshRetrofit));

        if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor(
                    new AuthRedactingLogger()
            );
            loggingInterceptor.redactHeader("Authorization");
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);
            clientBuilder.addInterceptor(loggingInterceptor);
        }

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(clientBuilder.build())
                .addConverterFactory(gsonConverter)
                .build();
        api = retrofit.create(BloodDonorApi.class);
    }

    public static ApiClient getInstance(Context context) {
        ApiClient result = instance;
        if (result == null) {
            synchronized (ApiClient.class) {
                result = instance;
                if (result == null) {
                    result = new ApiClient(context);
                    instance = result;
                }
            }
        }
        return result;
    }

    public BloodDonorApi getApi() {
        return api;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    private static final class AuthRedactingLogger implements HttpLoggingInterceptor.Logger {
        private final ThreadLocal<Boolean> redactAuthExchange =
                ThreadLocal.withInitial(() -> false);

        @Override
        public void log(String message) {
            boolean requestOrResponseLine = message.startsWith("--> ")
                    || message.startsWith("<-- ");
            if (requestOrResponseLine) {
                boolean authEndpoint = message.contains("/auth/");
                redactAuthExchange.set(authEndpoint);
                android.util.Log.d("BloodDonorHttp", message);
                return;
            }

            if (redactAuthExchange.get()) {
                if (message.startsWith("<-- END HTTP")) {
                    android.util.Log.d("BloodDonorHttp", message);
                    redactAuthExchange.remove();
                } else if (message.startsWith("--> END")) {
                    android.util.Log.d("BloodDonorHttp", "[auth body redacted]");
                } else if (message.startsWith("<-- HTTP FAILED")) {
                    android.util.Log.d("BloodDonorHttp", "[auth exchange failed]");
                    redactAuthExchange.remove();
                } else {
                    android.util.Log.d("BloodDonorHttp", "[auth data redacted]");
                }
                return;
            }

            android.util.Log.d("BloodDonorHttp", message);
        }
    }
}
