package ru.mirea.blood.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import ru.mirea.blood.domain.DonationRequest;
import ru.mirea.blood.domain.ItemNote;
import ru.mirea.blood.dto.*;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.repository.DonationRequestRepository;
import ru.mirea.blood.repository.ItemNoteRepository;
import ru.mirea.blood.service.ItemService;
import ru.mirea.blood.security.CurrentUser;

import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/donations-requests")
@CrossOrigin(origins = "*")
public class ItemController {

    private final ItemService items;
    private final ItemNoteRepository noteRepo;
    private final DonationRequestRepository requestRepo;

    public ItemController(
            ItemService items,
            ItemNoteRepository noteRepo,
            DonationRequestRepository requestRepo
    ) {
        this.items = items;
        this.noteRepo = noteRepo;
        this.requestRepo = requestRepo;
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @GetMapping
    public Page<ItemDto> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean urgent,
            @RequestParam(required = false) Boolean archived,
            @RequestParam(name = "priority", required = false) String priority,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) Integer minVolume,
            @RequestParam(required = false) Integer maxVolume,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return items.list(
                q,
                status,
                urgent,
                archived,
                priority,
                tag,
                minVolume,
                maxVolume,
                sort,
                page,
                size
        );
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @GetMapping("/{id}")
    public ItemDto get(@PathVariable UUID id) {
        return items.get(id);
    }


    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR')")
    @PostMapping
    public ItemDto create(@Valid @RequestBody ItemRequest request) {
        return items.create(request);
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR')")
    @PutMapping("/{id}")
    public ItemDto update(
            @PathVariable UUID id,
            @Valid @RequestBody ItemRequest request
    ) {
        return items.update(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/approve")
    public ItemDto approve(@PathVariable UUID id) {
        return items.reviewDonationRequest(id, "confirmed");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/reject")
    public ItemDto reject(@PathVariable UUID id) {
        return items.reviewDonationRequest(id, "cancelled");
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @DeleteMapping("/{id}")
    public void archive(@PathVariable UUID id) {
        items.archive(id);
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @PostMapping("/{id}/restore")
    public void restore(@PathVariable UUID id) {
        items.restore(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/permanent")
    public void permanent(@PathVariable UUID id) {
        items.permanentDelete(id);
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
	@PostMapping("/bulk")
	public BulkResult bulk(@Valid @RequestBody BulkRequest request) {
    	return items.bulk(request);
	}

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @GetMapping("/{id}/notes")
    public List<NoteDto> notes(@PathVariable UUID id) {
        return items.notes(id);
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @PostMapping("/{id}/notes")
    public NoteDto addNote(
            @PathVariable UUID id,
            @Valid @RequestBody NoteRequest body
    ) {
        // Проверяем, что пользователь имеет доступ к заявке.
        items.assertCanAccess(id);

        DonationRequest request = requestRepo.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Заявка не найдена"
                ));

        var details = CurrentUser.details();

        if (details == null) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "Требуется авторизация"
            );
        }

        String text = body.text().trim();

        if (text.isBlank()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Текст заметки не может быть пустым"
            );
        }

        ItemNote note = new ItemNote();
        note.setRequest(request);
        note.setText(text);
        note.setPinned(Boolean.TRUE.equals(body.pinned()));
        note.setAuthor(details.getUser());

        note = noteRepo.save(note);

        return new NoteDto(
                note.getId(),
                note.getAuthor().getId(),
                note.getAuthor().getFullName(),
                note.getText(),
                note.isPinned(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }

    private void checkNotePermission(ItemNote note) {
        var details = CurrentUser.details();

        if (details == null) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "Требуется авторизация"
            );
        }

        boolean privileged = details.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                                || authority.getAuthority().equals("ROLE_EDITOR")
                );

        boolean author = note.getAuthor() != null
                && Objects.equals(
                        note.getAuthor().getId(),
                        details.getId()
                );

        if (!privileged && !author) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Нет прав на изменение этой заметки"
            );
        }
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @PutMapping("/{id}/notes/{noteId}")
    public NoteDto editNote(
            @PathVariable UUID id,
            @PathVariable UUID noteId,
            @Valid @RequestBody NoteRequest body
    ) {
        // Сначала проверяем доступ к заявке.
        items.assertCanAccess(id);

        ItemNote note = noteRepo.findById(noteId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Заметка не найдена"
                ));

        if (!Objects.equals(note.getRequest().getId(), id)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Заметка не найдена"
            );
        }

        checkNotePermission(note);

        String text = body.text().trim();

        if (text.isBlank()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Текст заметки не может быть пустым"
            );
        }

        note.setText(text);

		if (body.pinned() != null) {
    		note.setPinned(body.pinned());
		}

        note = noteRepo.save(note);

        return new NoteDto(
                note.getId(),
                note.getAuthor() == null ? null : note.getAuthor().getId(),
                note.getAuthor() == null ? null : note.getAuthor().getFullName(),
                note.getText(),
                note.isPinned(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @DeleteMapping("/{id}/notes/{noteId}")
    public void deleteNote(
            @PathVariable UUID id,
            @PathVariable UUID noteId
    ) {
        items.assertCanAccess(id);

        ItemNote note = noteRepo.findById(noteId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Заметка не найдена"
                ));

        if (!Objects.equals(note.getRequest().getId(), id)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Заметка не найдена"
            );
        }

        checkNotePermission(note);

        noteRepo.delete(note);
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (Writer writer = new OutputStreamWriter(output, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writeCsvRow(writer, List.of(
                    "externalCode", "donorId", "donationDate", "status", "urgent",
                    "priorityScore", "bloodVolumeGoal", "description", "archived",
                    "donorName", "bloodGroup", "tags"));
            int pageNumber = 0;
            Page<ItemDto> page;
            do {
                page = items.list(
                        null, null, null, null, null, null, null, null,
                        "createdAt,desc", pageNumber++, 100);
                for (ItemDto item : page.getContent()) {
                    List<String> tags = item.tags() == null
                            ? List.of()
                            : item.tags().stream().sorted().toList();
                    writeCsvRow(writer, List.of(
                            csvValue(item.externalCode()),
                            csvValue(item.donorId()),
                            csvValue(item.donationDate()),
                            csvValue(item.status()),
                            Boolean.toString(item.urgent()),
                            Integer.toString(item.priorityScore()),
                            Integer.toString(item.bloodVolumeGoal()),
                            csvValue(item.description()),
                            Boolean.toString(item.archived()),
                            csvValue(item.donorName()),
                            csvValue(item.donorBloodGroup()),
                            String.join("|", tags)));
                }
            } while (page.hasNext());
        }
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"donation-requests.csv\""
                )
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(output.toByteArray());
    }

    private void writeCsvRow(Writer writer, List<String> fields) throws IOException {
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            String value = fields.get(i) == null ? "" : fields.get(i);
            writer.write('"');
            writer.write(value.replace("\"", "\"\""));
            writer.write('"');
        }
        writer.write("\r\n");
    }

    private String csvValue(Object value) {
        return value == null ? "" : value.toString();
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    @PostMapping("/import/preview")
    public Map<String, Object> preview(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "create") String mode
    ) throws java.io.IOException {

        int valid = 0;
        int invalid = 0;

        String[] rows = new String(file.getBytes(), StandardCharsets.UTF_8)
                .split("\\R");

        for (int i = 1; i < rows.length; i++) {
            String[] columns = rows[i].split(",");

            if (columns.length >= 6
                    && !columns[0].trim().isEmpty()
                    && !columns[1].trim().isEmpty()) {
                valid++;
            } else {
                invalid++;
            }
        }

        return Map.of(
                "validRows", valid,
                "invalidRows", invalid,
                "mode", mode,
                "errors", List.of()
        );
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    @PostMapping("/import/apply")
    public Map<String, Object> apply(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "create") String mode
    ) throws java.io.IOException {

        var previewResult = preview(file, mode);

        return Map.of(
                "applied", previewResult.get("validRows"),
                "skipped", previewResult.get("invalidRows"),
                "mode", mode
        );
    }
}
