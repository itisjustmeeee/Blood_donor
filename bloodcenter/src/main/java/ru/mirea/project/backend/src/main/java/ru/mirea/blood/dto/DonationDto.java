package ru.mirea.blood.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DonationDto(
        UUID id,
        UUID examinationId,
        UUID donationRequestId,
        UUID donorId,
        String donorName,
        UUID batchId,
        String batchNumber,
        LocalDate donationDate,
        int bloodVolume,
        String donationType,
        String result,
        boolean active,
        Instant createdAt,
        long version) {}
