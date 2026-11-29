package ru.mirea.blood.filter;

import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

import ru.mirea.blood.domain.DonationRequest;
import ru.mirea.blood.error.ApiException;

import java.util.*;

public final class DonationRequestSpecification {
	private DonationRequestSpecification() {
	}
	
	public static Specification<DonationRequest> search(
        String q,
        String status,
        Boolean urgent,
        Boolean archived,
        String calculatedPriority,
        String tag,
        Integer minVolume,
        Integer maxVolume
	) {
    	return (root, query, cb) -> {
        	List<Predicate> predicates = new ArrayList<>();

        	if (q != null && !q.isBlank()) {
            	String like = "%" + q.trim().toLowerCase() + "%";

            	predicates.add(cb.or(
                    cb.like(cb.lower(root.get("externalCode")), like),
                    cb.like(cb.lower(root.get("description")), like),
                    cb.like(cb.lower(root.get("donor").get("fullName")), like)
            	));
        	}

        	if (status != null && !status.isBlank()) {
            	predicates.add(cb.equal(root.get("status"), status));
        	}

        	if (urgent != null) {
            	predicates.add(cb.equal(root.get("urgent"), urgent));
        	}

        	if (archived != null) {
            	predicates.add(cb.equal(root.get("archived"), archived));
        	}

        	if (minVolume != null) {
            	predicates.add(cb.greaterThanOrEqualTo(
                    root.get("bloodVolumeGoal"), minVolume
            	));
        	}

        	if (maxVolume != null) {
            	predicates.add(cb.lessThanOrEqualTo(
                    root.get("bloodVolumeGoal"), maxVolume
            	));
        	}

        	if (minVolume != null && maxVolume != null && minVolume > maxVolume) {
            	throw new IllegalArgumentException(
                    "minVolume не может быть больше maxVolume"
            	);
        	}

        	if (tag != null && !tag.isBlank()) {
            	Join<Object, Object> tags = root.join("tags", JoinType.INNER);

            	predicates.add(cb.equal(
                    cb.lower(tags.get("name")),
                    tag.trim().toLowerCase()
            	));

            	query.distinct(true);
        	}

        	if (calculatedPriority != null && !calculatedPriority.isBlank()) {
            	switch (calculatedPriority.trim().toUpperCase()) {
                	case "HIGH" -> predicates.add(cb.and(
                		cb.isFalse(root.get("archived")),
                		cb.isTrue(root.get("urgent"))
					));

                	case "MEDIUM" -> predicates.add(cb.and(
                		cb.isFalse(root.get("archived")),
                		cb.isFalse(root.get("urgent")),
                		cb.greaterThanOrEqualTo(root.get("priorityScore"), 70)
					));

                	case "NORMAL" -> predicates.add(cb.and(
                		cb.isFalse(root.get("archived")),
                		cb.isFalse(root.get("urgent")),
                		cb.lessThan(root.get("priorityScore"), 70)
					));

                	case "ARCHIVED" -> predicates.add(
                		cb.isTrue(root.get("archived"))
        			);

                	default -> throw new ApiException(
                		HttpStatus.BAD_REQUEST,
                		"Недопустимый приоритет"
                    );
            	}
        	}

        	return cb.and(predicates.toArray(new Predicate[0]));
    	};
	}

}
