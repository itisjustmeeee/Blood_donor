package ru.mirea.blood.dto;
import java.time.Instant;
import java.util.UUID;
public record NoteDto(UUID id, UUID authorId, String authorName, String text, boolean pinned, Instant createdAt,
		Instant updatedAt) {
}
