package ru.mirea.blood.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.*;
public record ItemRequest(@NotBlank @Size(max = 50) String externalCode, @NotNull UUID donorId,
		@NotNull LocalDate donationDate,
		@NotBlank @Pattern(regexp = "created|confirmed|completed|cancelled") String status, boolean urgent,
		@Min(0) @Max(100) int priorityScore, @Min(1) @Max(450) int bloodVolumeGoal, @Size(max = 500) String description,
		Set<@Size(max = 50) String> tags, Long version) {
}
