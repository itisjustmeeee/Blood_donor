package ru.mirea.blood.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @NotBlank
    @Email
    @Size(max = 100)
    String username,

    @NotBlank
    @Size(max = 150)
    String fullName,

    @NotBlank
    String role
) {}