package ru.mirea.project.android.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordValidatorTest {
    @Test
    public void acceptsFictionalPasswordWithEveryRequiredCharacterType() {
        assertTrue(Validators.isValidPassword("Qz7!mN4#tR"));
    }

    @Test
    public void rejectsValuesBelowAndAboveLengthBounds() {
        assertFalse(Validators.isValidPassword("Qz7!mN4#"));
        assertFalse(Validators.isValidPassword("Q" + "x".repeat(198) + "7!"));
    }

    @Test
    public void rejectsPasswordMissingUppercaseOrLowercase() {
        assertFalse(Validators.isValidPassword("qz7!mn4#tr"));
        assertFalse(Validators.isValidPassword("QZ7!MN4#TR"));
    }

    @Test
    public void rejectsPasswordMissingDigitOrSpecialCharacter() {
        assertFalse(Validators.isValidPassword("Qz!mN#tRxy"));
        assertFalse(Validators.isValidPassword("Qz7mN4tRxy"));
    }

    @Test
    public void rejectsNullAndWhitespaceOnlyValues() {
        assertFalse(Validators.isValidPassword(null));
        assertFalse(Validators.isValidPassword("          "));
    }
}
