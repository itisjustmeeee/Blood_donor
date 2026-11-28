package ru.mirea.blood.dto;
import java.util.*;
public record TokenResponse(String accessToken, String refreshToken, String tokenType, boolean mustChangePassword,
		Set<String> roles) {
}
