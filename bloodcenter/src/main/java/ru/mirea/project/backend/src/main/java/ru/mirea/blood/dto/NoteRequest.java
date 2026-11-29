package ru.mirea.blood.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank(message = "Текст заметки не может быть пустым")
        @Size(max = 1000, message = "Максимальная длина заметки — 1000 символов")
        String text,

        Boolean pinned
) {
}