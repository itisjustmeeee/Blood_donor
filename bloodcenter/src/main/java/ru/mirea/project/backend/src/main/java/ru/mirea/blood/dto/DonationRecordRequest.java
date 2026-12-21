package ru.mirea.blood.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record DonationRecordRequest(
        @NotNull UUID examinationId,
        @NotNull UUID donationRequestId,
        @NotNull UUID batchId,
        @NotNull LocalDate donationDate,
        @Positive int bloodVolume,
        @NotBlank @Size(max = 30) String donationType,
        @NotBlank @Size(max = 30) String result) {}
