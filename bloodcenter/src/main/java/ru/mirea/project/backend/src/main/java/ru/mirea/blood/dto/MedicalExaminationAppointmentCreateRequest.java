package ru.mirea.blood.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record MedicalExaminationAppointmentCreateRequest(
        @NotNull LocalDate requestedDate,
        @Size(max = 500) String note) {}
