package ru.mirea.blood.dto;
import java.time.*;
import java.util.*;
public record ItemDto(UUID id, String externalCode, UUID donorId, String donorName, String donorBloodGroup,
		LocalDate donationDate, String status, boolean urgent, int priorityScore, int bloodVolumeGoal,
		String calculatedPriority, String description, Set<String> tags, boolean archived, long version,
		Instant createdAt, Instant updatedAt) {
}
