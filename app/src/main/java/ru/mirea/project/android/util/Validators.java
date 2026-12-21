package ru.mirea.project.android.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class Validators {
    private Validators() {
    }

    public static boolean isValidPassword(String password) {
        if (password == null || password.length() < 10 || password.length() > 200) {
            return false;
        }

        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasDigit = false;
        boolean hasSpecialCharacter = false;

        for (int i = 0; i < password.length(); i++) {
            char character = password.charAt(i);
            hasUppercase |= Character.isUpperCase(character);
            hasLowercase |= Character.isLowerCase(character);
            hasDigit |= Character.isDigit(character);
            hasSpecialCharacter |= !Character.isLetterOrDigit(character)
                    && !Character.isWhitespace(character);
        }

        return hasUppercase && hasLowercase && hasDigit && hasSpecialCharacter;
    }

    public static boolean isValidRegistrationPassword(String password) {
        if (password == null || password.length() < 10 || password.length() > 200) {
            return false;
        }

        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char character = password.charAt(i);
            hasUppercase |= Character.isUpperCase(character);
            hasLowercase |= Character.isLowerCase(character);
            hasDigit |= Character.isDigit(character);
        }
        return hasUppercase && hasLowercase && hasDigit;
    }

    public static boolean isNonBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidIsoDate(String value) {
        if (!isNonBlank(value)) {
            return false;
        }
        try {
            LocalDate.parse(value.trim());
            return true;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    public static boolean isInRange(int value, int minimum, int maximum) {
        return value >= minimum && value <= maximum;
    }
}
