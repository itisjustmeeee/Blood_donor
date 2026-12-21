package ru.mirea.blood.repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.blood.domain.BloodBatch;
import java.util.*;
public interface BloodBatchRepository extends JpaRepository<BloodBatch, UUID> {
    boolean existsByBatchNumber(String batchNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select batch from BloodBatch batch where batch.id = :id")
    Optional<BloodBatch> findByIdForUpdate(@Param("id") UUID id);
}
