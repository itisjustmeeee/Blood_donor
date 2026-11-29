
package ru.mirea.blood.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.mirea.blood.domain.DonationRequest;

import java.util.Optional;
import java.util.UUID;

public interface DonationRequestRepository
        extends JpaRepository<DonationRequest, UUID>,
                JpaSpecificationExecutor<DonationRequest> {

    Optional<DonationRequest> findByExternalCode(String externalCode);

    boolean existsByExternalCode(String externalCode);
}
