package ru.mirea.blood.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateUserRequest(
        @NotBlank
        @Size(max = 150)
        String fullName,

        @NotBlank
        @Size(max = 100)
        String username,

        @NotNull
        Boolean active,

        @NotNull
        @Size(min = 1)
        Set<String> roles
) {}