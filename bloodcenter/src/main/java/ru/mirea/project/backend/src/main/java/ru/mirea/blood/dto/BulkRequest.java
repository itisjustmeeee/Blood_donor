package ru.mirea.blood.dto;

import jakarta.validation.constraints.*;
import java.util.Set;
import java.util.UUID;

public record BulkRequest(

        @NotEmpty(message = "Необходимо указать заявки")
        @Size(max = 500, message = "Максимум 500 заявок за операцию")
        Set<@NotNull UUID> ids,

        @NotBlank(message = "Необходимо указать операцию")
        @Pattern(
                regexp = "archive|restore|status|add_tag|remove_tag",
                message = "Неизвестная операция"
        )
        String operation,

        @Pattern(
                regexp = "created|confirmed|completed|cancelled",
                message = "Недопустимый статус"
        )
        String status,

        @Size(max = 50)
        String tag
) {
}