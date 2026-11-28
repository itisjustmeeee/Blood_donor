package ru.mirea.blood;
import org.junit.jupiter.api.Test;
import ru.mirea.blood.security.PasswordPolicy;
import static org.junit.jupiter.api.Assertions.*;
class PasswordPolicyTest {
	private final PasswordPolicy policy = new PasswordPolicy();
	@Test
	void weakPasswordRejected() {
		assertThrows(IllegalArgumentException.class, () -> policy.validate("weak"));
	}
	@Test
	void strongPasswordAccepted() {
		assertDoesNotThrow(() -> policy.validate("StrongPass1"));
	}
}
