package ru.mirea.blood.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.domain.BloodGroup;
import ru.mirea.blood.repository.BloodGroupRepository;

@RestController
@RequestMapping("/api/blood-group")
@CrossOrigin(origins = "*")
public class BloodGroupController {
	private final BloodGroupRepository repo;

	public BloodGroupController(BloodGroupRepository repo) {
		this.repo = repo;
	}

	@GetMapping
	public List<BloodGroup> list() {
		return repo.findAll();
	}

	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	public BloodGroup create(@RequestBody BloodGroup bloodGroup) {
		bloodGroup.setId(null);
		return repo.save(bloodGroup);
	}

	@PreAuthorize("hasRole('ADMIN')")
	@PutMapping("/{id}")
	public BloodGroup update(@PathVariable UUID id, @RequestBody BloodGroup request) {
		BloodGroup bloodGroup = repo.findById(id).orElseThrow();
		bloodGroup.setCode(request.getCode());
		bloodGroup.setName(request.getName());
		bloodGroup.setEnabled(request.isEnabled());
		return repo.save(bloodGroup);
	}
}