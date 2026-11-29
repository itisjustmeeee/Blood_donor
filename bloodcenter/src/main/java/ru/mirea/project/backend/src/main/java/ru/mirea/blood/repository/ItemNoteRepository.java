
package ru.mirea.blood.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.ItemNote;

import java.util.List;
import java.util.UUID;

public interface ItemNoteRepository
        extends JpaRepository<ItemNote, UUID> {

    List<ItemNote> findByRequest_IdOrderByPinnedDescCreatedAtDesc(
            UUID requestId
    );
}
