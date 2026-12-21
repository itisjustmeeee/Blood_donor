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
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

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
import java.io.StringReader;
import java.io.Writer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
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

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @PostMapping("/import/preview")
    public Map<String, Object> preview(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "create") String mode
    ) throws java.io.IOException {
        requireCreateMode(mode);
        List<Map<String, Object>> errors = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        int valid = 0;
        for (CsvImportRow row : parseImport(file)) {
            try {
                if (row.parseError() != null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, row.parseError());
                }
                if (!codes.add(row.request().externalCode())) {
                    throw new ApiException(HttpStatus.CONFLICT, "Повторный внешний код в CSV");
                }
                items.validateImported(row.request());
                valid++;
            } catch (ApiException | IllegalArgumentException exception) {
                errors.add(Map.of("row", row.rowNumber(), "message", safeMessage(exception)));
            }
        }
        return Map.of(
                "validRows", valid,
                "invalidRows", errors.size(),
                "mode", mode,
                "errors", errors
        );
    }

    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    @PostMapping("/import/apply")
    public Map<String, Object> apply(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "create") String mode
    ) throws java.io.IOException {
        requireCreateMode(mode);
        List<Map<String, Object>> errors = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        int applied = 0;
        List<CsvImportRow> rows = parseImport(file);
        for (CsvImportRow row : rows) {
            try {
                if (row.parseError() != null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, row.parseError());
                }
                if (!codes.add(row.request().externalCode())) {
                    throw new ApiException(HttpStatus.CONFLICT, "Повторный внешний код в CSV");
                }
                items.createImported(row.request());
                applied++;
            } catch (ApiException | IllegalArgumentException exception) {
                errors.add(Map.of("row", row.rowNumber(), "message", safeMessage(exception)));
            }
        }
        return Map.of(
                "applied", applied,
                "skipped", errors.size(),
                "mode", mode,
                "errors", errors
        );
    }

    private List<CsvImportRow> parseImport(MultipartFile file) throws java.io.IOException {
        if (file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CSV-файл пуст");
        }
        if (file.getSize() > 10L * 1024 * 1024) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Размер CSV не должен превышать 10 МБ");
        }
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .build();
        try (CSVParser parser = CSVParser.parse(new StringReader(content), format)) {
            Set<String> headers = parser.getHeaderMap().keySet();
            Set<String> requiredHeaders = new HashSet<>(Set.of("donationDate", "bloodVolumeGoal"));
            if (!CurrentUser.has("ROLE_DONOR")) {
                requiredHeaders.add("externalCode");
            }
            if (!headers.containsAll(requiredHeaders)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "CSV должен содержать " + String.join(", ", requiredHeaders)
                );
            }
            List<CSVRecord> records = parser.getRecords();
            if (records.size() > 5000) {
                throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "CSV не должен содержать более 5000 строк");
            }
            List<CsvImportRow> result = new ArrayList<>();
            for (CSVRecord record : records) {
                int rowNumber = Math.toIntExact(record.getRecordNumber() + 1);
                if (!record.isConsistent()) {
                    throw new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Некорректное число колонок в строке " + rowNumber
                    );
                }
                try {
                    result.add(new CsvImportRow(rowNumber, toItemRequest(record)));
                } catch (ApiException | IllegalArgumentException exception) {
                    result.add(new CsvImportRow(rowNumber, null, safeMessage(exception)));
                }
            }
            return result;
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Некорректный CSV: " + safeMessage(exception));
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Не удалось прочитать CSV: " + safeMessage(exception));
        }
    }

    private ItemRequest toItemRequest(CSVRecord record) {
        boolean donorImport = CurrentUser.has("ROLE_DONOR");
        String externalCode = donorImport
                ? "REQ-" + UUID.randomUUID()
                : csvField(record, "externalCode", true);
        if (externalCode.length() > 50) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "externalCode длиннее 50 символов");
        }
        UUID donorId = donorImport
                ? items.currentDonorId()
                : parseUuid(csvField(record, "donorId", true), "donorId");
        LocalDate donationDate;
        try {
            donationDate = LocalDate.parse(csvField(record, "donationDate", true));
        } catch (DateTimeParseException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "donationDate должна быть в формате ГГГГ-ММ-ДД");
        }
        int bloodVolumeGoal = parseInteger(csvField(record, "bloodVolumeGoal", true), "bloodVolumeGoal");
        int priorityScore = parseInteger(csvField(record, "priorityScore", false), "priorityScore", 0);
        if (bloodVolumeGoal < 1 || bloodVolumeGoal > 450) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "bloodVolumeGoal должен быть от 1 до 450");
        }
        if (priorityScore < 0 || priorityScore > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "priorityScore должен быть от 0 до 100");
        }
        String description = csvField(record, "description", false);
        if (description.length() > 500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "description длиннее 500 символов");
        }
        Set<String> tags = csvField(record, "tags", false).isBlank()
                ? Set.of()
                : java.util.Arrays.stream(csvField(record, "tags", false).split("\\|"))
                        .map(String::trim)
                        .filter(tag -> !tag.isEmpty())
                        .collect(Collectors.toSet());
        if (tags.size() > 20 || tags.stream().anyMatch(tag -> tag.length() > 50)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "В CSV допускается не более 20 тегов по 50 символов");
        }
        String urgentValue = csvField(record, "urgent", false);
        if (!urgentValue.isEmpty() && !urgentValue.equalsIgnoreCase("true")
                && !urgentValue.equalsIgnoreCase("false")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "urgent должен быть true или false");
        }
        return new ItemRequest(
                externalCode,
                donorId,
                donationDate,
                "created",
                "true".equalsIgnoreCase(urgentValue),
                priorityScore,
                bloodVolumeGoal,
                description.isEmpty() ? null : description,
                tags,
                null
        );
    }

    private String csvField(CSVRecord record, String name, boolean required) {
        String value = record.isMapped(name) ? record.get(name).trim() : "";
        if (required && value.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, name + " обязателен");
        }
        return value;
    }

    private int parseInteger(String value, String field) {
        return parseInteger(value, field, Integer.MIN_VALUE);
    }

    private int parseInteger(String value, String field, int defaultValue) {
        if (value.isEmpty() && defaultValue != Integer.MIN_VALUE) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, field + " должен быть целым числом");
        }
    }

    private UUID parseUuid(String value, String field) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, field + " должен быть UUID");
        }
    }

    private String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "Некорректная строка" : message;
    }

    private void requireCreateMode(String mode) {
        if (!"create".equalsIgnoreCase(mode)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Поддерживается только режим импорта create");
        }
    }

    private record CsvImportRow(int rowNumber, ItemRequest request, String parseError) {
        private CsvImportRow(int rowNumber, ItemRequest request) {
            this(rowNumber, request, null);
        }
    }
}
