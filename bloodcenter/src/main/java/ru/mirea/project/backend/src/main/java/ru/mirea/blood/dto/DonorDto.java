
package ru.mirea.blood.dto;

import java.time.Instant;
import java.util.UUID;

public record DonorDto(
        UUID id,
        String fullName,
        int age,
        String email,
        String gender,
        int weight,
        String bloodGroupCode,
        String bloodGroupName,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        long version
) {}
