package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.*;
import java.util.*;
public interface ItemNoteRepository extends JpaRepository<ItemNote, UUID> {
	List<ItemNote> findByRequestIdOrderByPinnedDescCreatedAtDesc(UUID requestId);
}
