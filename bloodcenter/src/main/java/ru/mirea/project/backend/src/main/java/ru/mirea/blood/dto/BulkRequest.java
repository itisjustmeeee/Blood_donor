package ru.mirea.blood.dto;
import jakarta.validation.constraints.*;
import java.util.*;
public record BulkRequest(@NotEmpty Set<UUID> ids, @NotBlank String operation, String status, String tag) {
}
