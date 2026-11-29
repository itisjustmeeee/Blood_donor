package ru.mirea.blood.service;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.blood.domain.AuditRecord;
import ru.mirea.blood.repository.AuditRepository;
@Service
public class AuditService {
	private final AuditRepository repo;
	public AuditService(AuditRepository repo) {
		this.repo = repo;
	}
	
	@Transactional(readOnly = true)
	public Page<AuditRecord> list(int page, int size, String sort) {
    	size = Math.min(Math.max(size, 1), 100);
    	page = Math.max(page, 0);

    	String[] parts = (sort == null || sort.isBlank())
            ? new String[]{"createdAt", "desc"}
            : sort.split(",", -1);

    	String field = parts[0];

    	if (!java.util.List.of(
            "createdAt",
            "eventType",
            "entityType"
    	).contains(field)) {
        	field = "createdAt";
    	}

    	Sort.Direction direction =
            parts.length > 1 && "asc".equalsIgnoreCase(parts[1])
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

    	Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(direction, field)
    	);

    	return repo.findAll(pageable);
	}

}
