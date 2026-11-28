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
		String[] s = (sort == null || sort.isBlank()) ? new String[]{"createdAt", "desc"} : sort.split(",", -1);
		String f = java.util.List.of("createdAt", "eventType", "entityType").contains(s[0]) ? s[0] : "createdAt";
		return repo.findAll(PageRequest.of(Math.max(page, 0), size,
				org.springframework.data.domain.Sort.Direction.fromString(s.length > 1 ? s[1] : "desc"), f));
	}
}
