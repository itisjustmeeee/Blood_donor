package ru.mirea.blood.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MedicalExaminationRecordRequest(
        @NotNull UUID appointmentRequestId,
        @NotNull LocalDate examinationDate,
        BigDecimal hemoglobin,
        @Size(max = 20) String bloodPressure,
        @Size(max = 200) String conclusion,
        @NotBlank @Pattern(regexp = "accepted|rejected") @Size(max = 30) String admissionStatus) {}
