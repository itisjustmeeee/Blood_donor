package ru.mirea.blood.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record MedicalExaminationAppointmentDto(
        UUID id,
        UUID donorId,
        String donorName,
        LocalDate requestedDate,
        String note,
        String status,
        String reviewComment,
        String reviewedBy,
        Instant createdAt,
        long version) {}
