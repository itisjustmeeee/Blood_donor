package ru.mirea.project.android.security;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import ru.mirea.project.android.model.TokenResponseDto;
import ru.mirea.project.android.model.UserDto;

public final class SessionManager {
    public interface AuthStateListener {
        void onSessionExpired();

        default void onSessionClearFailed(Throwable error) {
        }
    }

    private static volatile SessionManager instance;

    private final EncryptedTokenStore tokenStore;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArrayList<AuthStateListener> listeners =
            new CopyOnWriteArrayList<>();
    private volatile String accessToken;
    private volatile UserDto currentUser;
    private volatile Set<String> roles = Collections.emptySet();

    public SessionManager(Context context) {
        tokenStore = new EncryptedTokenStore(context.getApplicationContext());
    }

    public static SessionManager getInstance(Context context) {
        SessionManager result = instance;
        if (result == null) {
            synchronized (SessionManager.class) {
                result = instance;
                if (result == null) {
                    result = new SessionManager(context.getApplicationContext());
                    instance = result;
                }
            }
        }
        return result;
    }

    public synchronized void setSession(
            String accessToken,
            String refreshToken,
            UserDto currentUser
    ) throws GeneralSecurityException, IOException {
        if (accessToken == null || accessToken.isEmpty()) {
            throw new IllegalArgumentException("Access-токен не должен быть пустым");
        }
        tokenStore.saveRefreshToken(refreshToken);
        this.accessToken = accessToken;
        this.currentUser = currentUser;
        this.roles = currentUser == null || currentUser.roles == null
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new HashSet<>(currentUser.roles));
    }

    public synchronized void setSession(
            TokenResponseDto tokens,
            UserDto currentUser
    ) throws GeneralSecurityException, IOException {
        if (tokens == null) {
            throw new IllegalArgumentException("Ответ с токенами отсутствует");
        }
        setSession(tokens.accessToken, tokens.refreshToken, currentUser);
        Set<String> responseRoles = tokens.roles;
        if ((responseRoles == null || responseRoles.isEmpty())
                && currentUser != null) {
            responseRoles = currentUser.roles;
        }
        roles = responseRoles == null
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new HashSet<>(responseRoles));
    }

    public synchronized void clear() throws IOException {
        accessToken = null;
        currentUser = null;
        roles = Collections.emptySet();
        tokenStore.clear();
    }

    public String getAccess() {
        return accessToken;
    }

    public boolean isLoggedIn() {
        return accessToken != null && !accessToken.isEmpty();
    }

    public UserDto getCurrentUser() {
        return currentUser;
    }

    public synchronized void updateCurrentUser(UserDto currentUser) {
        this.currentUser = currentUser;
        if (currentUser != null && currentUser.roles != null && !currentUser.roles.isEmpty()) {
            roles = Collections.unmodifiableSet(new HashSet<>(currentUser.roles));
        }
    }

    public boolean hasRole(String role) {
        if (role == null) {
            return false;
        }
        String normalized = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        return roles.contains(normalized);
    }

    public Set<String> getRoles() {
        return roles;
    }

    public String getRefreshToken() throws GeneralSecurityException {
        return tokenStore.getRefreshToken();
    }

    public void addAuthStateListener(AuthStateListener listener) {
        if (listener != null) {
            listeners.addIfAbsent(listener);
        }
    }

    public void removeAuthStateListener(AuthStateListener listener) {
        listeners.remove(listener);
    }

    public void onRefreshFailed() {
        IOException clearError = null;
        try {
            clear();
        } catch (IOException exception) {
            clearError = exception;
        }
        IOException finalClearError = clearError;
        mainHandler.post(() -> {
            for (AuthStateListener listener : listeners) {
                if (finalClearError != null) {
                    listener.onSessionClearFailed(finalClearError);
                }
                listener.onSessionExpired();
            }
        });
    }
}
