package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.Donation;
import java.util.*;
public interface DonationRepository extends JpaRepository<Donation, UUID> {
}
