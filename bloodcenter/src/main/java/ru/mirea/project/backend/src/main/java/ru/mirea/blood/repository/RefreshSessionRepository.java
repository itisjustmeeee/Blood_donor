package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.RefreshSession;

import java.time.Instant;
import java.util.*;
public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {
	Optional<RefreshSession> findByTokenHashAndRevokedFalse(String tokenHash);
	List<RefreshSession> findAllByUser_IdAndRevokedFalse(UUID userId);
	List<RefreshSession> findAllByExpiresAtBefore(Instant now);
}
