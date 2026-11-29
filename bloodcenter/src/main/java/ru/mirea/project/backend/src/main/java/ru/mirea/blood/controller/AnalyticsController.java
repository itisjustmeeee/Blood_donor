package ru.mirea.blood.controller;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.repository.*;
import ru.mirea.blood.domain.DonationRequest;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
@RestController
@RequestMapping("/api/analytics")
@CrossOrigin(origins = "*")
public class AnalyticsController {
	private final DashboardRepository dashboard;
	private final ru.mirea.blood.repository.DonationRequestRepository requests;
	public AnalyticsController(DashboardRepository d, ru.mirea.blood.repository.DonationRequestRepository r) {
		dashboard = d;
		requests = r;
	}
	@GetMapping("/summary")
	public Map<String, Object> summary() {
		Map<String, Long> byStatus = new LinkedHashMap<>(), byUrgency = new LinkedHashMap<>(),
				byPriority = new LinkedHashMap<>();
		for (DonationRequest r : requests.findAll()) {
			byStatus.merge(r.getStatus(), 1L, Long::sum);
			byUrgency.merge(r.isUrgent() ? "true" : "false", 1L, Long::sum);
			byPriority.merge(r.calculatedPriority(), 1L, Long::sum);
		}
		return Map.of("total", dashboard.countAllRequests(), "active", dashboard.countActive(), "archived",
				dashboard.countArchived(), "urgentCount", byUrgency.getOrDefault("true", 0L), "averageBloodVolumeGoal",
				dashboard.avgVolume(), "byStatus", byStatus, "byUrgency", byUrgency, "byCalculatedPriority",
				byPriority);
	}
	@GetMapping("/tags")
	public List<Map<String, Object>> tags() {
    	List<Map<String, Object>> result = new ArrayList<>();

    	for (Object[] row : dashboard.countRequestsByTag()) {
        	Map<String, Object> item = new LinkedHashMap<>();
        	item.put("tag", row[0]);
        	item.put("requestCount", row[1]);
        	result.add(item);
    	}

    	return result;
	}
	@GetMapping("/dynamics")
	public List<Map<String, Object>> dynamics(
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate from,

        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate to
	) {
    	if (from.isAfter(to)) {
        	throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Начальная дата не может быть позже конечной"
        	);
    	}

    	if (from.plusYears(2).isBefore(to)) {
        	throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Максимальный период аналитики — 2 года"
        	);
    	}

    	List<Map<String, Object>> result = new ArrayList<>();

    	for (Object[] row : dashboard.countRequestsByCreatedDate(from, to)) {
        	Map<String, Object> item = new LinkedHashMap<>();
        	item.put("date", row[0].toString());
        	item.put("requestCount", row[1]);
        	result.add(item);
    	}

    	return result;
	}
	@GetMapping("/blood-groups")
	public List<Map<String, Object>> bloodGroups() {
    	List<Map<String, Object>> result = new ArrayList<>();

    	for (Object[] row : dashboard.countRequestsByBloodGroup()) {
        	Map<String, Object> item = new LinkedHashMap<>();

        	item.put("code", row[0]);
        	item.put("name", row[1]);
        	item.put("requestCount", row[2]);

        	result.add(item);
    	}

    	return result;
	}
}
