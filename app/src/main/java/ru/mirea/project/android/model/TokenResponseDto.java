package ru.mirea.project.android.model;

import java.util.Set;

public class TokenResponseDto {
    public String accessToken;
    public String refreshToken;
    public String tokenType;
    public boolean mustChangePassword;
    public Set<String> roles;
}
