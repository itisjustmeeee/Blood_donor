package ru.mirea.project.android.util;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.text.NumberFormat;

public final class Formatters {
    private static final DateTimeFormatter INPUT_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("ru-RU"));

    private Formatters() {
    }

    public static String formatNumber(Number value) {
        if (value == null) {
            return "—";
        }
        NumberFormat numberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU"));
        numberFormat.setMaximumFractionDigits(2);
        numberFormat.setMinimumFractionDigits(0);
        return numberFormat.format(value);
    }

    public static String formatDate(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) {
            return "—";
        }
        try {
            return LocalDate.parse(isoDate, INPUT_DATE).format(DISPLAY_DATE);
        } catch (DateTimeParseException exception) {
            return isoDate;
        }
    }

    public static String formatDateTime(String isoDateTime) {
        if (isoDateTime == null || isoDateTime.trim().isEmpty()) {
            return "—";
        }
        try {
            return OffsetDateTime.parse(isoDateTime).format(
                    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru-RU"))
            );
        } catch (DateTimeParseException exception) {
            return isoDateTime;
        }
    }

    public static String formatStatus(String status) {
        return StatusUiMapper.statusLabel(status);
    }
}
