package ru.mirea.blood.dto;

import java.util.UUID;

public record CreatedUserResponse(
    UUID id,
    String username,
    String fullName,
    String role,
    String temporaryPassword,
    boolean temporaryPasswordChangeRequired
) {}