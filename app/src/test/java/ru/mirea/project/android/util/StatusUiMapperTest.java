package ru.mirea.project.android.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class StatusUiMapperTest {
    @Test
    public void mapsBackendStatusesToRussianUiLabels() {
        assertEquals("Создана", StatusUiMapper.statusLabel("created"));
        assertEquals("Подтверждена", StatusUiMapper.statusLabel("CONFIRMED"));
        assertEquals("Отменена", StatusUiMapper.statusLabel(" cancelled "));
    }

    @Test
    public void mapsMissingAndUnrecognizedStatusValues() {
        assertEquals("—", StatusUiMapper.statusLabel(null));
        assertEquals("—", StatusUiMapper.statusLabel("  "));
        assertEquals("На проверке", StatusUiMapper.statusLabel("На проверке"));
    }

    @Test
    public void mapsTextAndNullableBooleanValuesForUi() {
        assertEquals("Заявка на донацию", StatusUiMapper.textValue(" Заявка на донацию "));
        assertEquals("—", StatusUiMapper.textValue(null));
        assertEquals("Да", StatusUiMapper.booleanValue(true, "Да", "Нет"));
        assertEquals("Нет", StatusUiMapper.booleanValue(false, "Да", "Нет"));
        assertEquals("—", StatusUiMapper.booleanValue(null, "Да", "Нет"));
    }
}
