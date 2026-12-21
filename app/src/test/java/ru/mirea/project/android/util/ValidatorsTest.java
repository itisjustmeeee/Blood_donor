package ru.mirea.project.android.util;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ValidatorsTest {
    @Test
    public void acceptsPasswordMeetingAllRules() {
        assertTrue(Validators.isValidPassword("Qz7!mN4#tR"));
    }

    @Test
    public void rejectsPasswordMissingRequiredCharacterTypes() {
        assertFalse(Validators.isValidPassword("qz7!mn4#tr"));
        assertFalse(Validators.isValidPassword("QZ7!MN4#TR"));
        assertFalse(Validators.isValidPassword("Qz!mN#tRxy"));
        assertFalse(Validators.isValidPassword("Qz7mN4tRxy"));
    }

    @Test
    public void rejectsPasswordOutsideAllowedLength() {
        assertFalse(Validators.isValidPassword("Ab1!short"));
        assertFalse(Validators.isValidPassword("A" + "b".repeat(198) + "1!"));
    }
}
