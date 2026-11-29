
package ru.mirea.blood.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditDto(
        UUID id,
        String correlationId,
        UUID userId,
        String eventType,
        String entityType,
        UUID entityUuid,
        String description,
        Instant createdAt
) {}
