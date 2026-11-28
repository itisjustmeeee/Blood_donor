package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.RefreshSession;
import java.util.*;
public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {
	Optional<RefreshSession> findByTokenHashAndRevokedFalse(String tokenHash);
}
