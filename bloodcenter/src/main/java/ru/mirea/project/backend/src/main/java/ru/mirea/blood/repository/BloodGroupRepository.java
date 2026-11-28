package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.BloodGroup;
import java.util.*;
public interface BloodGroupRepository extends JpaRepository<BloodGroup, UUID> {
	Optional<BloodGroup> findByCode(String code);
}
