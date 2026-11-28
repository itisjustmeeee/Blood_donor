package ru.mirea.blood.controller;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.repository.*;
import ru.mirea.blood.domain.DonationRequest;
import java.util.*;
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
}
