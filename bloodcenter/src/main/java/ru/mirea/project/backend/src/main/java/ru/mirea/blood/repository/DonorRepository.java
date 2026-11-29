
package ru.mirea.blood.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.Donor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DonorRepository extends JpaRepository<Donor, UUID> {

    Optional<Donor> findByUser_Id(UUID userId);

    boolean existsByUser_Id(UUID userId);

    @Override
    @EntityGraph(attributePaths = {"bloodGroup"})
    List<Donor> findAll();
}
