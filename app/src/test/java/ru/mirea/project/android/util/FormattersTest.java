package ru.mirea.project.android.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FormattersTest {
    @Test
    public void formatsNumbersAndMissingValues() {
        assertEquals("12,5", Formatters.formatNumber(12.5));
        assertEquals("—", Formatters.formatNumber(null));
    }

    @Test
    public void formatsIsoDatesAndPreservesInvalidDates() {
        assertEquals("20.12.2026", Formatters.formatDate("2026-12-20"));
        assertEquals("не-дата", Formatters.formatDate("не-дата"));
        assertEquals("—", Formatters.formatDate(null));
    }

    @Test
    public void translatesKnownStatusValuesAndPreservesUnknownValues() {
        assertEquals("Создана", Formatters.formatStatus("created"));
        assertEquals("Срочная", Formatters.formatStatus("true"));
        assertEquals("На рассмотрении", Formatters.formatStatus("На рассмотрении"));
        assertEquals("—", Formatters.formatStatus(null));
    }
}
