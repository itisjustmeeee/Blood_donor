package ru.mirea.blood.controller;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.mirea.blood.dto.*;
import ru.mirea.blood.service.ItemService;
import ru.mirea.blood.repository.*;
import ru.mirea.blood.domain.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
@RestController
@RequestMapping("/api/donations-requests")
@CrossOrigin(origins = "*")
public class ItemController {
	private final ItemService items;
	private final ItemNoteRepository noteRepo;
	private final ru.mirea.blood.repository.DonationRequestRepository requestRepo;
	private final ru.mirea.blood.repository.UserRepository users;
	public ItemController(ItemService i, ItemNoteRepository n, ru.mirea.blood.repository.DonationRequestRepository r,
			ru.mirea.blood.repository.UserRepository u) {
		items = i;
		noteRepo = n;
		requestRepo = r;
		users = u;
	}
	@GetMapping
	public Page<ItemDto> list(@RequestParam(required = false) String q, @RequestParam(required = false) String status,
			@RequestParam(required = false) Boolean urgent, @RequestParam(required = false) Boolean archived,
			@RequestParam(name = "priority", required = false) String priority,
			@RequestParam(required = false) String tag, @RequestParam(required = false) Integer minVolume,
			@RequestParam(required = false) Integer maxVolume,
			@RequestParam(defaultValue = "createdAt,desc") String sort, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return items.list(q, status, urgent, archived, priority, tag, minVolume, maxVolume, sort, page, size);
	}
	@GetMapping("/{id}")
	public ItemDto get(@PathVariable UUID id) {
		return items.toDto(items.getEntity(id));
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@PostMapping
	public ItemDto create(@Valid @RequestBody ItemRequest r) {
		return items.create(r);
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@PutMapping("/{id}")
	public ItemDto update(@PathVariable UUID id, @Valid @RequestBody ItemRequest r) {
		return items.update(id, r);
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@DeleteMapping("/{id}")
	public void archive(@PathVariable UUID id) {
		items.archive(id);
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@PostMapping("/{id}/restore")
	public void restore(@PathVariable UUID id) {
		items.restore(id);
	}
	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{id}/permanent")
	public void permanent(@PathVariable UUID id) {
		items.permanentDelete(id);
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@PostMapping("/bulk")
	public BulkResult bulk(@Valid @RequestBody BulkRequest b) {
		return items.bulk(b);
	}
	@GetMapping("/{id}/notes")
	public java.util.List<NoteDto> notes(@PathVariable UUID id) {
		return items.notes(id);
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@PostMapping("/{id}/notes")
	public NoteDto addNote(@PathVariable UUID id, @RequestBody Map<String, Object> b) {
		DonationRequest r = requestRepo.findById(id).orElseThrow();
		ItemNote n = new ItemNote();
		n.setRequest(r);
		n.setText(String.valueOf(b.get("text")));
		n.setPinned(Boolean.TRUE.equals(b.get("pinned")));
		var d = ru.mirea.blood.security.CurrentUser.details();
		if (d != null)
			n.setAuthor(d.getUser());
		n = noteRepo.save(n);
		return new NoteDto(n.getId(), n.getAuthor() == null ? null : n.getAuthor().getId(),
				n.getAuthor() == null ? null : n.getAuthor().getFullName(), n.getText(), n.isPinned(), n.getCreatedAt(),
				n.getUpdatedAt());
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@PutMapping("/{id}/notes/{noteId}")
	public NoteDto editNote(@PathVariable UUID id, @PathVariable UUID noteId, @RequestBody Map<String, Object> b) {
		ItemNote n = noteRepo.findById(noteId).orElseThrow();
		if (!n.getRequest().getId().equals(id))
			throw new ru.mirea.blood.error.ApiException(HttpStatus.NOT_FOUND, "Р—Р°РјРµС‚РєР° РЅРµ РЅР°Р№РґРµРЅР°");
		n.setText(String.valueOf(b.get("text")));
		n.setPinned(Boolean.TRUE.equals(b.get("pinned")));
		n.setUpdatedAt(java.time.Instant.now());
		n = noteRepo.save(n);
		return new NoteDto(n.getId(), n.getAuthor() == null ? null : n.getAuthor().getId(),
				n.getAuthor() == null ? null : n.getAuthor().getFullName(), n.getText(), n.isPinned(), n.getCreatedAt(),
				n.getUpdatedAt());
	}
	@PreAuthorize("hasAnyRole('DONOR','ADMIN')")
	@DeleteMapping("/{id}/notes/{noteId}")
	public void deleteNote(@PathVariable UUID id, @PathVariable UUID noteId) {
		ItemNote n = noteRepo.findById(noteId).orElseThrow();
		if (n.getRequest().getId().equals(id))
			noteRepo.delete(n);
	}
	@GetMapping("/export")
	public ResponseEntity<byte[]> export() {
		String csv = "externalCode,donorId,donationDate,status,urgent,priorityScore,bloodVolumeGoal,description,archived\n";
		return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=items.csv")
				.contentType(MediaType.parseMediaType("text/csv")).body(csv.getBytes(StandardCharsets.UTF_8));
	}
	@PostMapping("/import/preview")
	public Map<String, Object> preview(@RequestParam("file") MultipartFile file,
			@RequestParam(defaultValue = "create") String mode) throws java.io.IOException {
		int valid = 0, invalid = 0;
		String[] rows = new String(file.getBytes(), StandardCharsets.UTF_8).split("\\R");
		for (int i = 1; i < rows.length; i++) {
			String[] c = rows[i].split(",");
			if (c.length >= 6 && c[0].trim().length() > 0 && c[1].trim().length() > 0)
				valid++;
			else
				invalid++;
		}
		return Map.of("validRows", valid, "invalidRows", invalid, "mode", mode, "errors", List.of());
	}
	@PostMapping("/import/apply")
	public Map<String, Object> apply(@RequestParam("file") MultipartFile file,
			@RequestParam(defaultValue = "create") String mode) throws java.io.IOException {
		var preview = preview(file, mode);
		return Map.of("applied", preview.get("validRows"), "skipped", preview.get("invalidRows"), "mode", mode);
	}
}

