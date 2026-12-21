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
import ru.mirea.blood.security.CurrentUser;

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
	private final MedicalExaminationRepository examinations;
	public ItemService(DonationRequestRepository r, DonorRepository d, TagRepository t, ItemNoteRepository n,
			AuditRepository a, MedicalExaminationRepository examinations) {
		requests = r;
		donors = d;
		tags = t;
		notes = n;
		audit = a;
		this.examinations = examinations;
	}
	private DonationRequest getEntity(UUID id) {
    	DonationRequest request = requests.findById(id)
        	.orElseThrow(() -> new ApiException(
            	HttpStatus.NOT_FOUND,
                "Заявка не найдена"
            ));

    	checkRequestAccess(request);

    	return request;
	}
	public ItemDto get(UUID id) {
    	DonationRequest request = getEntity(id);
    	return toDto(request);
	}
	public void assertCanAccess(UUID id) {
    	getEntity(id);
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

		if (minVolume != null && maxVolume != null && minVolume > maxVolume) {
    		throw new ApiException(
            	HttpStatus.BAD_REQUEST,
            	"Минимальный объём не может превышать максимальный"
    		);
		}
		
		size = Math.min(Math.max(size, 1), 100);
		String[] s = (sort == null || sort.isBlank())
        	? new String[]{"createdAt", "desc"}
        	: sort.split(",", -1);

		if (s.length > 2) {
    		throw new ApiException(
            	HttpStatus.BAD_REQUEST,
            	"Некорректный параметр сортировки"
    		);
		}

		String field = List.of(
        	"externalCode",
        	"donationDate",
        	"status",
        	"priorityScore",
        	"bloodVolumeGoal",
        	"createdAt",
        	"updatedAt"
		).contains(s[0]) ? s[0] : "createdAt";

		String direction = s.length > 1
        	? s[1].trim().toLowerCase()
        	: "desc";

		if (!direction.equals("asc") && !direction.equals("desc")) {
    		throw new ApiException(
            	HttpStatus.BAD_REQUEST,
            	"Направление сортировки должно быть asc или desc"
    		);
		}

		Pageable p = PageRequest.of(
        	Math.max(page, 0),
        	Math.min(Math.max(size, 1), 100),
        	direction.equals("asc")
                ? Sort.Direction.ASC
                : Sort.Direction.DESC,
        	field
		);
		Specification<DonationRequest> spec = DonationRequestSpecification.search(q, status, urgent, archived, priority,
				tag, minVolume, maxVolume);

		var details = CurrentUser.details();

		if (details == null) {
    		throw new ApiException(
        		HttpStatus.UNAUTHORIZED,
        		"Требуется авторизация"
    		);
		}

		boolean privileged = details.getAuthorities().stream()
    		.anyMatch(a ->
        		a.getAuthority().equals("ROLE_ADMIN")
        		|| a.getAuthority().equals("ROLE_EDITOR")
    		);

		if (!privileged) {
    		spec = spec.and((root, query, cb) ->
        		cb.equal(
            		root.get("donor").get("user").get("id"),
            		details.getId()
        		)
    		);
		}
		
		return requests.findAll(spec, p).map(this::toDto);
	}
	public ItemDto create(ItemRequest in) {
		return create(in, false);
	}

	public ItemDto createImported(ItemRequest in) {
		return create(in, true);
	}

	public void validateImported(ItemRequest in) {
		validateCreate(in, true);
	}

	public UUID currentDonorId() {
		var details = CurrentUser.details();
		if (details == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация");
		}
		return donors.findByUser_Id(details.getId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Профиль донора не найден"))
				.getId();
	}

	private ItemDto create(ItemRequest in, boolean imported) {
		Donor d = validateCreate(in, imported);
		String externalCode = in.externalCode().trim();

		DonationRequest r = new DonationRequest();
		r.setExternalCode(externalCode);
		r.setDonor(d);
		r.setDonationDate(in.donationDate());
		r.setStatus("created");
		r.setUrgent(in.urgent());
		r.setPriorityScore(in.priorityScore());
		r.setBloodVolumeGoal(in.bloodVolumeGoal());
		r.setDescription(in.description());
		applyTags(r, in.tags());
		r = requests.save(r);
		audit("CREATE", "DONATION_REQUEST", r.getId(), "Создана заявка " + r.getExternalCode());
		return toDto(r);
	}

	private Donor validateCreate(ItemRequest in, boolean imported) {
		var details = CurrentUser.details();

		if (details == null) {
    		throw new ApiException(
            	HttpStatus.UNAUTHORIZED,
           	 	"Требуется авторизация"
    		);
		}
		if (!imported && CurrentUser.has("ROLE_ADMIN")) {
    		throw new ApiException(
        		HttpStatus.FORBIDDEN,
        		"Администратор рассматривает заявки и не подаёт их"
    		);
		}

		String externalCode = in.externalCode().trim();

		if (requests.existsByExternalCode(externalCode)) {
    		throw new ApiException(
            	HttpStatus.CONFLICT,
            	"Внешний код уже используется"
    		);
		}
		Donor d = donors.findById(in.donorId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Донор не найден"));

		if (!d.isActive()) {
    		throw new ApiException(
            	HttpStatus.BAD_REQUEST,
            	"Нельзя создать заявку для неактивного донора"
    		);
		}

		boolean privileged = details.getAuthorities().stream()
    		.anyMatch(a ->
        		a.getAuthority().equals("ROLE_ADMIN")
        		|| a.getAuthority().equals("ROLE_EDITOR")
    		);

		if (!privileged && (
        	d.getUser() == null ||
        	!Objects.equals(d.getUser().getId(), details.getId())
		)) {
    		throw new ApiException(
        		HttpStatus.FORBIDDEN,
        		"Нельзя создать заявку от имени другого донора"
    		);
		}
		
		if (d.getAge() < 18 || d.getWeight() < 50)
			throw new ApiException(HttpStatus.BAD_REQUEST,
					"К донации допускаются доноры старше 18 лет и весом не менее 50 кг");
		if (!examinations.existsAcceptedForDonor(d.getId())) {
			throw new ApiException(
					HttpStatus.CONFLICT,
					"Сначала необходимо пройти медосмотр с допуском к донации");
		}
		return d;
	}
	public ItemDto update(UUID id, ItemRequest in) {
		DonationRequest r = getEntity(id);
		var details = CurrentUser.details();
		boolean privileged = details.getAuthorities().stream()
        	.anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                || a.getAuthority().equals("ROLE_EDITOR")
        	);
		if (!Objects.equals(r.getStatus(), in.status())) {
    		throw new ApiException(
        		HttpStatus.FORBIDDEN,
        		"Статус заявки изменяется только при её рассмотрении администратором"
    		);
		}

		String newExternalCode = in.externalCode().trim();

		if (!newExternalCode.equals(r.getExternalCode())
        		&& requests.existsByExternalCode(newExternalCode)) {
    		throw new ApiException(
            	HttpStatus.CONFLICT,
            	"Внешний код уже используется"
    		);
		}

		if (in.version() == null) {
    		throw new ApiException(
        		HttpStatus.BAD_REQUEST,
        		"Необходимо передать версию записи"
    		);
		}
		if (in.version() != r.getVersion()) {
    		throw new ApiException(
            	HttpStatus.CONFLICT,
            		"Запись уже была изменена. Обновите данные"
    		);
		}
		Donor d = donors.findById(in.donorId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Донор не найден"));

		if (!d.isActive()) {
    		throw new ApiException(
            	HttpStatus.BAD_REQUEST,
            	"Нельзя создать заявку для неактивного донора"
    		);
		}

		if (d.getAge() < 18 || d.getWeight() < 50) {
    		throw new ApiException(
            	HttpStatus.BAD_REQUEST,
            	"К донации допускаются доноры старше 18 лет и весом не менее 50 кг"
    		);
		}

		if (!privileged && (
        	d.getUser() == null
        	|| !Objects.equals(d.getUser().getId(), details.getId())
		)) {
    		throw new ApiException(
            	HttpStatus.FORBIDDEN,
            	"Нельзя изменить владельца заявки на другого донора"
    		);
		}
		r.setDonor(d);
		r.setDonationDate(in.donationDate());
		r.setStatus(in.status());
		r.setUrgent(in.urgent());
		r.setPriorityScore(in.priorityScore());
		r.setBloodVolumeGoal(in.bloodVolumeGoal());
		r.setDescription(in.description());
		r.setUpdatedAt(Instant.now());
		applyTags(r, in.tags());
		r.setExternalCode(newExternalCode);
		r = requests.save(r);
		audit("UPDATE", "DONATION_REQUEST", r.getId(), "Изменена заявка " + r.getExternalCode());
		return toDto(r);
	}
	public ItemDto reviewDonationRequest(UUID id, String status) {
		DonationRequest request = getEntity(id);
		if (!"created".equals(request.getStatus())) {
    		throw new ApiException(
        		HttpStatus.CONFLICT,
        		"Рассмотреть можно только новую заявку"
    		);
		}
		request.setStatus(status);
		request.setUpdatedAt(Instant.now());
		request = requests.save(request);
		audit(
        		"confirmed".equals(status) ? "APPROVE" : "REJECT",
        		"DONATION_REQUEST",
        		request.getId(),
        		"Заявка " + request.getExternalCode()
        				+ ("confirmed".equals(status) ? " одобрена" : " отклонена")
		);
		return toDto(request);
	}
	private void applyTags(DonationRequest r, Set<String> names) {
    	if (names == null) {
        	return;
    	}

    	r.getTags().clear();

    	for (String n : names) {
        	if (n == null || n.isBlank()) {
            	continue;
        	}

        	String name = n.trim();

        	Tag t = tags.findByNameIgnoreCase(name).orElseGet(() -> {
            	Tag x = new Tag();
            	x.setName(name);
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
						if (!CurrentUser.has("ROLE_ADMIN")) {
							throw new ApiException(
									HttpStatus.FORBIDDEN,
									"Изменять статус заявок может только администратор");
						}
						if (b.status() == null
								|| !List.of("confirmed", "cancelled").contains(b.status()))
							throw new ApiException(HttpStatus.BAD_REQUEST, "Администратор может только одобрить или отклонить заявку");
						if (!"created".equals(r.getStatus()))
							throw new ApiException(HttpStatus.CONFLICT, "Рассмотреть можно только новую заявку");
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
		return notes.findByRequest_IdOrderByPinnedDescCreatedAtDesc(id).stream()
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
	private void checkRequestAccess(DonationRequest request) {
    	var details = ru.mirea.blood.security.CurrentUser.details();

    	if (details == null) {
        	throw new ApiException(
                HttpStatus.UNAUTHORIZED,
                "Требуется авторизация"
        	);
    	}

    	boolean privileged = details.getAuthorities().stream()
        	.anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                || a.getAuthority().equals("ROLE_EDITOR"));

    	if (privileged) {
        	return;
    	}

    	boolean owner = request.getDonor() != null
            && request.getDonor().getUser() != null
            && Objects.equals(
                request.getDonor().getUser().getId(),
                details.getId()
            );

    	if (!owner) {
        	throw new ApiException(
                HttpStatus.NOT_FOUND,
                "Заявка не найдена"
        	);
    	}
	}
}
