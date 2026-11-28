package ru.mirea.blood.filter;

import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import ru.mirea.blood.domain.DonationRequest;
import java.util.*;

public final class DonationRequestSpecification {
	private DonationRequestSpecification() {
	}
	public static Specification<DonationRequest> search(String q, String status, Boolean urgent, Boolean archived,
			String calculatedPriority, String tag, Integer minVolume, Integer maxVolume) {
		return (root, query, cb) -> {
			List<Predicate> p = new ArrayList<>();
			if (q != null && !q.isBlank()) {
				String like = "%" + q.trim().toLowerCase() + "%";
				p.add(cb.or(cb.like(cb.lower(root.get("externalCode")), like),
						cb.like(cb.lower(root.get("description")), like),
						cb.like(cb.lower(root.get("donor").get("fullName")), like)));
			}
			if (status != null && !status.isBlank())
				p.add(cb.equal(root.get("status"), status));
			if (urgent != null)
				p.add(cb.equal(root.get("urgent"), urgent));
			if (archived != null)
				p.add(cb.equal(root.get("archived"), archived));
			if (minVolume != null)
				p.add(cb.greaterThanOrEqualTo(root.get("bloodVolumeGoal"), minVolume));
			if (maxVolume != null)
				p.add(cb.lessThanOrEqualTo(root.get("bloodVolumeGoal"), maxVolume));
			if (tag != null && !tag.isBlank()) {
				Join<Object, Object> tags = root.join("tags", JoinType.INNER);
				p.add(cb.equal(cb.lower(tags.get("name")), tag.trim().toLowerCase()));
				query.distinct(true);
			}
			if ("HIGH".equalsIgnoreCase(calculatedPriority))
				p.add(cb.equal(root.get("urgent"), true));
			else if ("NORMAL".equalsIgnoreCase(calculatedPriority))
				p.add(cb.equal(root.get("urgent"), false));
			return cb.and(p.toArray(Predicate[]::new));
		};
	}
}
