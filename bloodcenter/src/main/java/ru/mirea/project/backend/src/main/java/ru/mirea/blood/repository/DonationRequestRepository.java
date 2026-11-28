package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.*;
import ru.mirea.blood.domain.DonationRequest;
import java.util.*;
public interface DonationRequestRepository
		extends
			JpaRepository<DonationRequest, UUID>,
			JpaSpecificationExecutor<DonationRequest> {
	Optional<DonationRequest> findByExternalCode(String externalCode);
	boolean existsByExternalCode(String externalCode);
}
