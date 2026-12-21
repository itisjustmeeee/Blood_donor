package ru.mirea.project.android.model;

public class RefreshRequest {
    public String refreshToken;

    public RefreshRequest() {
    }

    public RefreshRequest(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
