
package ru.mirea.blood.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.Role;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByName(String name);
}
