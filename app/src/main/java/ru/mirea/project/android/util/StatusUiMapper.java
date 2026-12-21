package ru.mirea.project.android.util;

import java.util.Locale;

public final class StatusUiMapper {
    private StatusUiMapper() {
    }

    public static String statusLabel(String status) {
        if (status == null || status.trim().isEmpty()) {
            return "—";
        }
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "created":
                return "Создана";
            case "confirmed":
                return "Подтверждена";
            case "completed":
                return "Завершена";
            case "cancelled":
                return "Отменена";
            case "active":
                return "Активна";
            case "archived":
                return "Архивная";
            case "high":
                return "Высокий приоритет";
            case "medium":
                return "Средний приоритет";
            case "normal":
                return "Обычный приоритет";
            case "true":
                return "Срочная";
            case "false":
                return "Обычная";
            default:
                return status;
        }
    }

    public static String textValue(String value) {
        return value == null || value.trim().isEmpty() ? "—" : value.trim();
    }

    public static String booleanValue(Boolean value, String trueLabel, String falseLabel) {
        if (value == null) {
            return "—";
        }
        return value ? trueLabel : falseLabel;
    }
}
