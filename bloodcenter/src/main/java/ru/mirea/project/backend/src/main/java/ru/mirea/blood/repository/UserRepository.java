package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.AppUser;
import java.util.*;
public interface UserRepository extends JpaRepository<AppUser, UUID> {
	Optional<AppUser> findByUsername(String username);
	boolean existsByUsername(String username);
}
