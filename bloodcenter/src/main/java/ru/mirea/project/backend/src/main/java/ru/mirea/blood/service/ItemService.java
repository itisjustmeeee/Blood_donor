package ru.mirea.blood.service;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.blood.domain.*;
import ru.mirea.blood.dto.*;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.filter.DonationRequestSpecification;
import ru.mirea.blood.repository.*;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.util.*;
@Service
@Transactional
public class ItemService {
	private final DonationRequestRepository requests;
	private final DonorRepository donors;
	private final TagRepository tags;
	private final ItemNoteRepository notes;
	private final AuditRepository audit;
	public ItemService(DonationRequestRepository r, DonorRepository d, TagRepository t, ItemNoteRepository n,
			AuditRepository a) {
		requests = r;
		donors = d;
		tags = t;
		notes = n;
		audit = a;
	}
	public DonationRequest getEntity(UUID id) {
		return requests.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));
	}
	public ItemDto toDto(DonationRequest r) {
		String bg = r.getDonor().getBloodGroup() == null ? null : r.getDonor().getBloodGroup().getCode();
		return new ItemDto(r.getId(), r.getExternalCode(), r.getDonor().getId(), r.getDonor().getFullName(), bg,
				r.getDonationDate(), r.getStatus(), r.isUrgent(), r.getPriorityScore(), r.getBloodVolumeGoal(),
				r.calculatedPriority(), r.getDescription(),
				r.getTags().stream().map(Tag::getName).collect(java.util.stream.Collectors.toSet()), r.isArchived(),
				r.getVersion(), r.getCreatedAt(), r.getUpdatedAt());
	}
	@Transactional(readOnly = true)
	public Page<ItemDto> list(String q, String status, Boolean urgent, Boolean archived, String priority, String tag,
			Integer minVolume, Integer maxVolume, String sort, int page, int size) {
		size = Math.min(Math.max(size, 1), 100);
		String[] s = (sort == null || sort.isBlank()) ? new String[]{"createdAt", "desc"} : sort.split(",", -1);
		String field = List.of("externalCode", "donationDate", "status", "priorityScore", "bloodVolumeGoal",
				"createdAt", "updatedAt").contains(s[0]) ? s[0] : "createdAt";
		Pageable p = PageRequest.of(Math.max(page, 0), size,
				org.springframework.data.domain.Sort.Direction.fromString(s.length > 1 ? s[1] : "desc"), field);
		Specification<DonationRequest> spec = DonationRequestSpecification.search(q, status, urgent, archived, priority,
				tag, minVolume, maxVolume);
		return requests.findAll(spec, p).map(this::toDto);
	}
	public ItemDto create(ItemRequest in) {
		if (requests.existsByExternalCode(in.externalCode()))
			throw new ApiException(HttpStatus.CONFLICT, "Внешний код уже используется");
		Donor d = donors.findById(in.donorId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Донор не найден"));
		if (d.getAge() < 18 || d.getWeight() < 50)
			throw new ApiException(HttpStatus.BAD_REQUEST,
					"К донации допускаются доноры старше 18 лет и весом не менее 50 кг");
		DonationRequest r = new DonationRequest();
		r.setExternalCode(in.externalCode());
		r.setDonor(d);
		r.setDonationDate(in.donationDate());
		r.setStatus(in.status());
		r.setUrgent(in.urgent());
		r.setPriorityScore(in.priorityScore());
		r.setBloodVolumeGoal(in.bloodVolumeGoal());
		r.setDescription(in.description());
		applyTags(r, in.tags());
		r = requests.save(r);
		audit("CREATE", "DONATION_REQUEST", r.getId(), "Создана заявка " + r.getExternalCode());
		return toDto(r);
	}
	public ItemDto update(UUID id, ItemRequest in) {
		DonationRequest r = getEntity(id);
		if (in.version() != null && in.version() != r.getVersion())
			throw new ApiException(HttpStatus.CONFLICT, "Запись была измен��на другим пользователем");
		Donor d = donors.findById(in.donorId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Донор не найден"));
		r.setDonor(d);
		r.setDonationDate(in.donationDate());
		r.setStatus(in.status());
		r.setUrgent(in.urgent());
		r.setPriorityScore(in.priorityScore());
		r.setBloodVolumeGoal(in.bloodVolumeGoal());
		r.setDescription(in.description());
		r.setUpdatedAt(Instant.now());
		applyTags(r, in.tags());
		r = requests.save(r);
		audit("UPDATE", "DONATION_REQUEST", r.getId(), "Изменена заявка " + r.getExternalCode());
		return toDto(r);
	}
	private void applyTags(DonationRequest r, Set<String> names) {
		r.getTags().clear();
		if (names != null)
			for (String n : names) {
				if (n == null || n.isBlank())
					continue;
				Tag t = tags.findByNameIgnoreCase(n.trim()).orElseGet(() -> {
					Tag x = new Tag();
					x.setName(n.trim());
					return tags.save(x);
				});
				r.getTags().add(t);
			}
	}
	public void archive(UUID id) {
		DonationRequest r = getEntity(id);
		r.setArchived(true);
		r.setUpdatedAt(Instant.now());
		requests.save(r);
		audit("ARCHIVE", "DONATION_REQUEST", id, "Заявка архивирована");
	}
	public void restore(UUID id) {
		DonationRequest r = getEntity(id);
		r.setArchived(false);
		r.setUpdatedAt(Instant.now());
		requests.save(r);
		audit("RESTORE", "DONATION_REQUEST", id, "Заявка восстановлена");
	}
	public void permanentDelete(UUID id) {
		DonationRequest r = getEntity(id);
		requests.delete(r);
		audit("DELETE", "DONATION_REQUEST", id, "Заявка окончательно удалена");
	}
	public BulkResult bulk(BulkRequest b) {
		Map<UUID, String> errors = new LinkedHashMap<>();
		int ok = 0;
		for (UUID id : b.ids()) {
			try {
				DonationRequest r = getEntity(id);
				switch (b.operation()) {
					case "archive" -> r.setArchived(true);
					case "restore" -> r.setArchived(false);
					case "status" -> {
						if (b.status() == null
								|| !List.of("created", "confirmed", "completed", "cancelled").contains(b.status()))
							throw new ApiException(HttpStatus.BAD_REQUEST, "Некорректный статус");
						r.setStatus(b.status());
					}
					case "add_tag" -> {
						if (b.tag() == null || b.tag().isBlank())
							throw new ApiException(HttpStatus.BAD_REQUEST, "Тег не указан");
						Tag t = tags.findByNameIgnoreCase(b.tag().trim()).orElseGet(() -> {
							Tag x = new Tag();
							x.setName(b.tag().trim());
							return tags.save(x);
						});
						r.getTags().add(t);
					}
					case "remove_tag" -> {
						if (b.tag() == null)
							throw new ApiException(HttpStatus.BAD_REQUEST, "Тег не указан");
						r.getTags().removeIf(t -> t.getName().equalsIgnoreCase(b.tag()));
					}
					default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Неизвестная операция");
				}
				r.setUpdatedAt(Instant.now());
				requests.save(r);
				ok++;
			} catch (Exception e) {
				errors.put(id, e.getMessage());
			}
		}
		return new BulkResult(ok, errors);
	}
	public List<NoteDto> notes(UUID id) {
		getEntity(id);
		return notes.findByRequestIdOrderByPinnedDescCreatedAtDesc(id).stream()
				.map(n -> new NoteDto(n.getId(), n.getAuthor() == null ? null : n.getAuthor().getId(),
						n.getAuthor() == null ? null : n.getAuthor().getFullName(), n.getText(), n.isPinned(),
						n.getCreatedAt(), n.getUpdatedAt()))
				.toList();
	}
	private void audit(String event, String type, UUID id, String description) {
		AuditRecord r = new AuditRecord();
		r.setCorrelationId(org.springframework.web.context.request.RequestContextHolder.getRequestAttributes() == null
				? null
				: ((org.springframework.web.context.request.ServletRequestAttributes) org.springframework.web.context.request.RequestContextHolder
						.getRequestAttributes()).getRequest().getHeader("X-Correlation-ID"));
		r.setUserId(ru.mirea.blood.security.CurrentUser.id());
		r.setEventType(event);
		r.setEntityType(type);
		r.setEntityUuid(id);
		r.setDescription(description);
		audit.save(r);
	}
}
