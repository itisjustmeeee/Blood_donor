package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.BloodBatch;
import java.util.*;
public interface BloodBatchRepository extends JpaRepository<BloodBatch, UUID> {
}
