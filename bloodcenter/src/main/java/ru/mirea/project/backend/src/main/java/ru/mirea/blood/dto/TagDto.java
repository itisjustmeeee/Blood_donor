package ru.mirea.blood.dto;

import java.util.UUID;

public record TagDto(
    UUID id,
    String name
) {}