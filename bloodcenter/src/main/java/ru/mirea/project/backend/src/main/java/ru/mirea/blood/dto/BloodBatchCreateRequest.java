package ru.mirea.blood.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record BloodBatchCreateRequest(
        @NotBlank @Size(max = 255) String batchNumber,
        @NotNull UUID bloodGroupId,
        @NotNull LocalDate preparationDate,
        @NotNull LocalDate expirationDate,
        @NotNull @Positive Integer totalVolume) {}
