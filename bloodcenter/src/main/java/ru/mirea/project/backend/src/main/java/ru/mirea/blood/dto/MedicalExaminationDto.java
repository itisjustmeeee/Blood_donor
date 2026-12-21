package ru.mirea.blood.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record MedicalExaminationDto(
        UUID id,
        UUID requestId,
        String requestCode,
        UUID appointmentRequestId,
        UUID donorId,
        String donorName,
        String doctorName,
        LocalDate examinationDate,
        BigDecimal hemoglobin,
        String bloodPressure,
        String conclusion,
        String admissionStatus,
        Instant createdAt,
        long version) {}
