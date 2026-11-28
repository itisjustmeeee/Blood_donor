package ru.mirea.blood.security;
import org.springframework.stereotype.Component;
@Component
public class PasswordPolicy {
	public void validate(String p) {
		if (p == null || p.length() < 10 || p.length() > 200)
			throw new IllegalArgumentException("Пароль должен содержать от 10 до 200 символов");
		if (!p.matches(".*[A-ZА-Я].*") || !p.matches(".*[a-zа-я].*") || !p.matches(".*\\d.*"))
			throw new IllegalArgumentException("Пароль должен содержать буквы разного регистра и цифру");
	}
}
