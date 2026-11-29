
package ru.mirea.blood.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record ItemRequest(
        @NotBlank
        @Size(max = 50)
        String externalCode,

        @NotNull
        UUID donorId,

        @NotNull
        LocalDate donationDate,

        @NotBlank
        @Pattern(regexp = "created|confirmed|completed|cancelled")
        String status,

        boolean urgent,

        @Min(0)
        @Max(100)
        int priorityScore,

        @Min(1)
        @Max(450)
        int bloodVolumeGoal,

        @Size(max = 500)
        String description,

        @Size(max = 20)
        Set<@NotBlank @Size(max = 50) String> tags,

        @PositiveOrZero
        Long version
) {
}
