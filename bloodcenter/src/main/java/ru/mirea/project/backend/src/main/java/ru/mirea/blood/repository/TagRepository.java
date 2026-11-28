package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.Tag;
import java.util.*;
public interface TagRepository extends JpaRepository<Tag, UUID> {
	Optional<Tag> findByNameIgnoreCase(String name);
}
