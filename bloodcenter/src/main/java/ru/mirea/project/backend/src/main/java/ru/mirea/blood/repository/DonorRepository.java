package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.Donor;
import java.util.*;
public interface DonorRepository extends JpaRepository<Donor, UUID> {
	Optional<Donor> findByUser_Id(UUID userId);
	boolean existsByUser_Id(UUID userId);
}
