package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.*;
import ru.mirea.blood.domain.AuditRecord;
import java.util.UUID;
public interface AuditRepository extends JpaRepository<AuditRecord, UUID>, JpaSpecificationExecutor<AuditRecord> {
}
