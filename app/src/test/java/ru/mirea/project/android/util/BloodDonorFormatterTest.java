package ru.mirea.project.android.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BloodDonorFormatterTest {
    @Test
    public void formatsDonationVolumeAndMissingNumber() {
        assertEquals("450", Formatters.formatNumber(450));
        assertEquals("12,5", Formatters.formatNumber(12.5));
        assertEquals("—", Formatters.formatNumber(null));
    }

    @Test
    public void formatsDonationDateAndStatuses() {
        assertEquals("20.12.2026", Formatters.formatDate("2026-12-20"));
        assertEquals("Подтверждена", Formatters.formatStatus("confirmed"));
        assertEquals("—", Formatters.formatDate(null));
    }
}
