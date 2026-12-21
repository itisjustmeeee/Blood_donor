package ru.mirea.project.android.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RegistrationPasswordValidatorTest {
    @Test
    public void acceptsBackendValidPasswordWithoutSpecialCharacter() {
        assertTrue(Validators.isValidRegistrationPassword("RiverStone2026"));
    }

    @Test
    public void rejectsPasswordMissingRequiredCharacterTypes() {
        assertFalse(Validators.isValidRegistrationPassword("riverstone2026"));
        assertFalse(Validators.isValidRegistrationPassword("RIVERSTONE2026"));
        assertFalse(Validators.isValidRegistrationPassword("RiverStonePass"));
    }

    @Test
    public void rejectsPasswordOutsideBackendLengthBounds() {
        assertFalse(Validators.isValidRegistrationPassword("River2026"));
        assertFalse(Validators.isValidRegistrationPassword("A" + "b".repeat(199) + "1"));
    }
}
