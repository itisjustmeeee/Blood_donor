package ru.mirea.blood;
import org.junit.jupiter.api.Test;
import ru.mirea.blood.domain.DonationRequest;
import static org.junit.jupiter.api.Assertions.*;
class PriorityTest {
	@Test
	void urgentRequestHasHighPriority() {
		DonationRequest r = new DonationRequest();
		r.setUrgent(true);
		assertEquals("HIGH", r.calculatedPriority());
	}
}
