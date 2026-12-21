package ru.mirea.project.android.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.IOException;
import java.security.GeneralSecurityException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.project.android.model.ChangePasswordRequest;
import ru.mirea.project.android.model.LoginRequest;
import ru.mirea.project.android.model.RefreshRequest;
import ru.mirea.project.android.model.TokenResponseDto;
import ru.mirea.project.android.net.ApiClient;
import ru.mirea.project.android.net.NetworkErrorHandler;
import ru.mirea.project.android.security.SessionManager;

public class AuthViewModel extends AndroidViewModel {
    public enum Status {
        IDLE,
        LOADING,
        AUTHENTICATED,
        MUST_CHANGE_PASSWORD,
        ERROR
    }

    public static final class State {
        public final Status status;
        public final String message;

        private State(Status status, String message) {
            this.status = status;
            this.message = message;
        }
    }

    private final SessionManager sessionManager;
    private final MutableLiveData<State> state = new MutableLiveData<>(
            new State(Status.IDLE, null)
    );
    private boolean requestInProgress;
    private boolean restoreAttempted;

    public AuthViewModel(@NonNull Application application) {
        super(application);
        sessionManager = SessionManager.getInstance(application);
    }

    public LiveData<State> getState() {
        return state;
    }

    public void restoreSessionIfAvailable() {
        if (restoreAttempted || requestInProgress) {
            return;
        }
        restoreAttempted = true;

        if (sessionManager.isLoggedIn()) {
            publish(Status.AUTHENTICATED, null);
            return;
        }

        final String refreshToken;
        try {
            refreshToken = sessionManager.getRefreshToken();
        } catch (GeneralSecurityException exception) {
            String clearError = clearInvalidSession();
            publish(clearError == null ? Status.IDLE : Status.ERROR, clearError);
            return;
        }

        if (refreshToken == null || refreshToken.isEmpty()) {
            publish(Status.IDLE, null);
            return;
        }

        requestInProgress = true;
        publish(Status.LOADING, null);
        Call<TokenResponseDto> call = ApiClient.getInstance(getApplication())
                .getApi()
                .refresh(new RefreshRequest(refreshToken));
        call.enqueue(new Callback<TokenResponseDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<TokenResponseDto> call,
                    @NonNull Response<TokenResponseDto> response
            ) {
                requestInProgress = false;
                if (!response.isSuccessful()) {
                    String message = NetworkErrorHandler.fromResponse(response).getMessage();
                    String clearError = clearInvalidSession();
                    publish(Status.ERROR, clearError == null ? message : clearError);
                    return;
                }
                acceptTokens(response.body());
            }

            @Override
            public void onFailure(
                    @NonNull Call<TokenResponseDto> call,
                    @NonNull Throwable throwable
            ) {
                requestInProgress = false;
                if (!call.isCanceled()) {
                    String message = NetworkErrorHandler.fromException(throwable).getMessage();
                    String clearError = clearInvalidSession();
                    publish(Status.ERROR, clearError == null ? message : clearError);
                }
            }
        });
    }

    public void login(String login, String password) {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        publish(Status.LOADING, null);
        Call<TokenResponseDto> call = ApiClient.getInstance(getApplication())
                .getApi()
                .login(new LoginRequest(login, password));
        call.enqueue(new Callback<TokenResponseDto>() {
            @Override
            public void onResponse(
                    @NonNull Call<TokenResponseDto> call,
                    @NonNull Response<TokenResponseDto> response
            ) {
                requestInProgress = false;
                if (!response.isSuccessful()) {
                    publish(Status.ERROR, NetworkErrorHandler.fromResponse(response).getMessage());
                    return;
                }
                acceptTokens(response.body());
            }

            @Override
            public void onFailure(
                    @NonNull Call<TokenResponseDto> call,
                    @NonNull Throwable throwable
            ) {
                requestInProgress = false;
                if (!call.isCanceled()) {
                    publish(Status.ERROR, NetworkErrorHandler.fromException(throwable).getMessage());
                }
            }
        });
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        publish(Status.LOADING, null);
        Call<Void> call = ApiClient.getInstance(getApplication())
                .getApi()
                .changePassword(
                        null,
                        new ChangePasswordRequest(oldPassword, newPassword)
                );
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(
                    @NonNull Call<Void> call,
                    @NonNull Response<Void> response
            ) {
                requestInProgress = false;
                if (response.isSuccessful()) {
                    publish(Status.AUTHENTICATED, null);
                } else {
                    publish(Status.ERROR, NetworkErrorHandler.fromResponse(response).getMessage());
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable throwable) {
                requestInProgress = false;
                if (!call.isCanceled()) {
                    publish(Status.ERROR, NetworkErrorHandler.fromException(throwable).getMessage());
                }
            }
        });
    }

    private void acceptTokens(TokenResponseDto tokens) {
        if (tokens == null || isEmpty(tokens.accessToken) || isEmpty(tokens.refreshToken)) {
            String clearError = clearInvalidSession();
            if (clearError != null) {
                publish(Status.ERROR, clearError);
                return;
            }
            publish(Status.ERROR, "Сервер вернул неполные данные сессии.");
            return;
        }

        try {
            sessionManager.setSession(tokens, null);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException exception) {
            String clearError = clearInvalidSession();
            publish(Status.ERROR, clearError == null
                    ? "Не удалось безопасно сохранить сессию. Попробуйте войти снова."
                    : clearError);
            return;
        }

        publish(tokens.mustChangePassword
                ? Status.MUST_CHANGE_PASSWORD
                : Status.AUTHENTICATED, null);
    }

    private String clearInvalidSession() {
        try {
            sessionManager.clear();
            return null;
        } catch (IOException ignored) {
            return "Не удалось очистить локальную сессию. Перезапустите приложение.";
        }
    }

    private void publish(Status status, String message) {
        state.setValue(new State(status, message));
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
