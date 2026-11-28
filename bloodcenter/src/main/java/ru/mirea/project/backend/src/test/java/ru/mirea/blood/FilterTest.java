package ru.mirea.blood;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import ru.mirea.blood.filter.DonationRequestSpecification;
class FilterTest {
	@Test
	void specificationIsCreatedSafely() {
		assertNotNull(DonationRequestSpecification.search("иван", "created", true, false, null, null, 100, 450));
	}
}
