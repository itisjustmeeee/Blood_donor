package ru.mirea.blood.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.blood.domain.BloodBatch;
import ru.mirea.blood.domain.Donation;
import ru.mirea.blood.domain.DonationRequest;
import ru.mirea.blood.domain.Donor;
import ru.mirea.blood.domain.Doctor;
import ru.mirea.blood.domain.MedicalExamination;
import ru.mirea.blood.domain.MedicalExaminationAppointmentRequest;
import ru.mirea.blood.dto.DonationDto;
import ru.mirea.blood.dto.DonationRecordRequest;
import ru.mirea.blood.dto.MedicalExaminationAppointmentCreateRequest;
import ru.mirea.blood.dto.MedicalExaminationAppointmentDto;
import ru.mirea.blood.dto.MedicalExaminationDto;
import ru.mirea.blood.dto.MedicalExaminationRecordRequest;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.repository.BloodBatchRepository;
import ru.mirea.blood.repository.DonationRepository;
import ru.mirea.blood.repository.DonationRequestRepository;
import ru.mirea.blood.repository.DonorRepository;
import ru.mirea.blood.repository.DoctorRepository;
import ru.mirea.blood.repository.MedicalExaminationAppointmentRequestRepository;
import ru.mirea.blood.repository.MedicalExaminationRepository;
import ru.mirea.blood.security.AppUserDetails;
import ru.mirea.blood.security.CurrentUser;

@Service
@Transactional
public class MedicalWorkflowService {
    private final MedicalExaminationAppointmentRequestRepository appointmentRequests;
    private final MedicalExaminationRepository examinations;
    private final DonationRepository donations;
    private final DonationRequestRepository donationRequests;
    private final DonorRepository donors;
    private final DoctorRepository doctors;
    private final BloodBatchRepository batches;

    public MedicalWorkflowService(
            MedicalExaminationAppointmentRequestRepository appointmentRequests,
            MedicalExaminationRepository examinations,
            DonationRepository donations,
            DonationRequestRepository donationRequests,
            DonorRepository donors,
            DoctorRepository doctors,
            BloodBatchRepository batches) {
        this.appointmentRequests = appointmentRequests;
        this.examinations = examinations;
        this.donations = donations;
        this.donationRequests = donationRequests;
        this.donors = donors;
        this.doctors = doctors;
        this.batches = batches;
    }

    @Transactional(readOnly = true)
    public List<MedicalExaminationAppointmentDto> listAppointmentRequests() {
        AppUserDetails user = requireUser();
        List<MedicalExaminationAppointmentRequest> rows =
                isPrivileged(user)
                        ? appointmentRequests.findAll()
                        : appointmentRequests.findAllByDonor_User_Id(user.getId());
        return rows.stream().map(this::toAppointmentDto).toList();
    }

    public MedicalExaminationAppointmentDto createAppointmentRequest(
            MedicalExaminationAppointmentCreateRequest request) {
        AppUserDetails user = requireDonor();
        Donor donor = donors.findByUser_Id(user.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Профиль донора не найден"));
        if (!donor.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Профиль донора неактивен");
        }

        MedicalExaminationAppointmentRequest row =
                new MedicalExaminationAppointmentRequest();
        row.setDonor(donor);
        row.setRequestedDate(request.requestedDate());
        row.setNote(trimToNull(request.note()));
        return toAppointmentDto(appointmentRequests.save(row));
    }

    public MedicalExaminationAppointmentDto reviewAppointmentRequest(
            UUID id, String decision, String reviewComment) {
        AppUserDetails user = requireAdmin();
        MedicalExaminationAppointmentRequest row = appointmentRequests.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Заявка на медосмотр не найдена"));
        if (!"pending".equals(row.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Рассмотреть можно только ожидающую заявку");
        }
        if (!List.of("approved", "rejected").contains(decision)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Недопустимое решение");
        }
        row.setStatus(decision);
        row.setReviewComment(trimToNull(reviewComment));
        row.setReviewedBy(user.getUser());
        row.setUpdatedAt(Instant.now());
        return toAppointmentDto(appointmentRequests.save(row));
    }

    @Transactional(readOnly = true)
    public List<MedicalExaminationDto> listExaminations() {
        AppUserDetails user = requireUser();
        List<MedicalExamination> rows =
                isPrivileged(user)
                        ? examinations.findAll()
                        : examinations.findAllVisibleToDonor(user.getId());
        return rows.stream().map(this::toExaminationDto).toList();
    }

    public MedicalExaminationDto createExamination(MedicalExaminationRecordRequest request) {
        AppUserDetails user = requireAdmin();
        MedicalExaminationAppointmentRequest appointment =
                appointmentRequests.findById(request.appointmentRequestId())
                        .orElseThrow(() -> new ApiException(
                                HttpStatus.NOT_FOUND, "Заявка на медосмотр не найдена"));
        if (!"approved".equals(appointment.getStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Сначала одобрите заявку на медосмотр");
        }
        if (examinations.existsByAppointmentRequest_Id(appointment.getId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Результат осмотра для этой заявки уже внесён");
        }
        if (request.hemoglobin() != null
                && request.hemoglobin().signum() <= 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST, "Гемоглобин должен быть положительным числом");
        }

        MedicalExamination examination = new MedicalExamination();
        examination.setAppointmentRequest(appointment);
        Doctor doctor = doctors.findByUser_Id(user.getId()).orElseGet(() -> {
            Doctor created = new Doctor();
            created.setUser(user.getUser());
            created.setFullName(user.getUser().getFullName());
            created.setEmail(user.getUser().getUsername());
            return doctors.save(created);
        });
        examination.setDoctor(doctor);
        examination.setExaminationDate(request.examinationDate());
        examination.setHemoglobin(request.hemoglobin());
        examination.setBloodPressure(trimToNull(request.bloodPressure()));
        examination.setConclusion(trimToNull(request.conclusion()));
        examination.setAdmissionStatus(request.admissionStatus().trim());
        return toExaminationDto(examinations.save(examination));
    }

    @Transactional(readOnly = true)
    public List<DonationDto> listDonations() {
        AppUserDetails user = requireUser();
        List<Donation> rows =
                isPrivileged(user)
                        ? donations.findAll()
                        : donations.findAllVisibleToDonor(user.getId());
        return rows.stream().map(this::toDonationDto).toList();
    }

    public DonationDto createDonation(DonationRecordRequest request) {
        requireAdmin();
        MedicalExamination examination = examinations.findById(request.examinationId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Медосмотр не найден"));
        if (!"accepted".equalsIgnoreCase(examination.getAdmissionStatus())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Донор не допущен к донации по результатам осмотра");
        }

        DonationRequest donationRequest = donationRequests.findById(request.donationRequestId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Заявка на донацию не найдена"));
        if (!"confirmed".equals(donationRequest.getStatus()) || donationRequest.isArchived()) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Заявка на донацию должна быть одобрена и активна");
        }
        if (!sameDonor(examination, donationRequest)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Медосмотр и заявка на донацию должны принадлежать одному донору");
        }
        if (donations.existsByDonationRequest_Id(donationRequest.getId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "Для заявки уже внесена фактическая донация");
        }
        if (donations.existsByExamination_Id(examination.getId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "По этому медосмотру уже зарегистрирована донация");
        }

        BloodBatch batch = batches.findByIdForUpdate(request.batchId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Партия крови не найдена"));
        if (!batch.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Партия крови неактивна");
        }
        Donor donor = donationRequest.getDonor();
        if (donor.getBloodGroup() == null
                || batch.getBloodGroup() == null
                || !donor.getBloodGroup().getId().equals(batch.getBloodGroup().getId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Группа крови партии не совпадает с группой крови донора");
        }
        if (request.bloodVolume() > 450) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST, "Объём донации не может превышать 450 мл");
        }
        long remainingVolume =
                batch.getTotalVolume() - donations.sumBloodVolumeByBatchId(batch.getId());
        if (request.bloodVolume() > remainingVolume) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "В партии недостаточно крови для указанного объёма");
        }

        Donation donation = new Donation();
        donation.setExamination(examination);
        donation.setDonationRequest(donationRequest);
        donation.setBatch(batch);
        donation.setDonationDate(request.donationDate());
        donation.setBloodVolume(request.bloodVolume());
        donation.setDonationType(request.donationType().trim());
        donation.setResult(request.result().trim());
        return toDonationDto(donations.save(donation));
    }

    private MedicalExaminationAppointmentDto toAppointmentDto(
            MedicalExaminationAppointmentRequest row) {
        return new MedicalExaminationAppointmentDto(
                row.getId(),
                row.getDonor().getId(),
                row.getDonor().getFullName(),
                row.getRequestedDate(),
                row.getNote(),
                row.getStatus(),
                row.getReviewComment(),
                row.getReviewedBy() == null ? null : row.getReviewedBy().getFullName(),
                row.getCreatedAt(),
                row.getVersion());
    }

    private MedicalExaminationDto toExaminationDto(MedicalExamination row) {
        MedicalExaminationAppointmentRequest appointment = row.getAppointmentRequest();
        DonationRequest request = row.getRequest();
        Donor donor = appointment != null
                ? appointment.getDonor()
                : request == null ? null : request.getDonor();
        return new MedicalExaminationDto(
                row.getId(),
                request == null ? null : request.getId(),
                request == null ? null : request.getExternalCode(),
                appointment == null ? null : appointment.getId(),
                donor == null ? null : donor.getId(),
                donor == null ? null : donor.getFullName(),
                row.getDoctor() == null ? null : row.getDoctor().getFullName(),
                row.getExaminationDate(),
                row.getHemoglobin(),
                row.getBloodPressure(),
                row.getConclusion(),
                row.getAdmissionStatus(),
                row.getCreatedAt(),
                row.getVersion());
    }

    private DonationDto toDonationDto(Donation row) {
        MedicalExamination examination = row.getExamination();
        MedicalExaminationAppointmentRequest appointment =
                examination == null ? null : examination.getAppointmentRequest();
        DonationRequest examRequest =
                examination == null ? null : examination.getRequest();
        DonationRequest request = row.getDonationRequest() != null
                ? row.getDonationRequest()
                : examRequest;
        Donor donor = request != null
                ? request.getDonor()
                : appointment == null ? null : appointment.getDonor();
        return new DonationDto(
                row.getId(),
                examination == null ? null : examination.getId(),
                request == null ? null : request.getId(),
                donor == null ? null : donor.getId(),
                donor == null ? null : donor.getFullName(),
                row.getBatch() == null ? null : row.getBatch().getId(),
                row.getBatch() == null ? null : row.getBatch().getBatchNumber(),
                row.getDonationDate(),
                row.getBloodVolume(),
                row.getDonationType(),
                row.getResult(),
                row.isActive(),
                row.getCreatedAt(),
                row.getVersion());
    }

    private boolean sameDonor(MedicalExamination examination, DonationRequest request) {
        Donor examDonor = examination.getAppointmentRequest() != null
                ? examination.getAppointmentRequest().getDonor()
                : examination.getRequest() == null ? null : examination.getRequest().getDonor();
        return examDonor != null
                && request.getDonor() != null
                && examDonor.getId().equals(request.getDonor().getId());
    }

    private AppUserDetails requireUser() {
        AppUserDetails user = CurrentUser.details();
        if (user == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация");
        }
        return user;
    }

    private AppUserDetails requireDonor() {
        AppUserDetails user = requireUser();
        if (!CurrentUser.has("ROLE_DONOR") || CurrentUser.has("ROLE_ADMIN")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Заявку может подать только донор");
        }
        return user;
    }

    private AppUserDetails requireAdmin() {
        AppUserDetails user = requireUser();
        if (!CurrentUser.has("ROLE_ADMIN")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Действие доступно только администратору");
        }
        return user;
    }

    private boolean isPrivileged(AppUserDetails user) {
        return user.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                                || authority.getAuthority().equals("ROLE_EDITOR"));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
