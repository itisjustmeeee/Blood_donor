package ru.mirea.blood.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import ru.mirea.blood.domain.*;
import ru.mirea.blood.repository.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import ru.mirea.blood.dto.DonorDto;
import ru.mirea.blood.dto.BloodBatchCreateRequest;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.security.CurrentUser;
import ru.mirea.blood.service.BloodBatchService;
import org.springframework.http.HttpStatus;

@RestController
@CrossOrigin(origins = "*")
public class AuxiliaryController {

    private final DonorRepository donors;
    private final BloodBatchRepository batches;
    private final MedicalExaminationRepository exams;
    private final DonationRepository donations;
    private final BloodGroupRepository groups;
    private final DonationRequestRepository requests;
    private final BloodBatchService batchService;

    public AuxiliaryController(
            DonorRepository donors,
            BloodBatchRepository batches,
            MedicalExaminationRepository exams,
            DonationRepository donations,
            BloodGroupRepository groups,
            DonationRequestRepository requests,
            BloodBatchService batchService
    ) {
        this.donors = donors;
        this.batches = batches;
        this.exams = exams;
        this.donations = donations;
        this.groups = groups;
        this.requests = requests;
        this.batchService = batchService;
    }

    // Просмотр доноров: EDITOR и ADMIN

    
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    @GetMapping("/api/donors")
    public List<DonorDto> donorList() {
        return donors.findAll().stream()
            .map(donor -> new DonorDto(
                donor.getId(),
                donor.getFullName(),
                donor.getAge(),
                donor.getEmail(),
                donor.getGender(),
                donor.getWeight(),
                donor.getBloodGroup() != null
                    ? donor.getBloodGroup().getCode()
                    : null,
                donor.getBloodGroup() != null
                    ? donor.getBloodGroup().getName()
                    : null,
                donor.isActive(),
                donor.getCreatedAt(),
                donor.getUpdatedAt(),
                donor.getVersion()
            ))
            .toList();
    }

    @PreAuthorize("hasRole('DONOR')")
    @GetMapping("/api/donors/me")
    public DonorDto currentDonor() {
        var details = CurrentUser.details();
        Donor donor = donors.findByUser_Id(details.getId()).orElseThrow();
        return new DonorDto(
            donor.getId(),
            donor.getFullName(),
            donor.getAge(),
            donor.getEmail(),
            donor.getGender(),
            donor.getWeight(),
            donor.getBloodGroup() == null ? null : donor.getBloodGroup().getCode(),
            donor.getBloodGroup() == null ? null : donor.getBloodGroup().getName(),
            donor.isActive(),
            donor.getCreatedAt(),
            donor.getUpdatedAt(),
            donor.getVersion()
        );
    }

    // Создание донора: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/donors")
    public Donor donorCreate(@RequestBody Map<String, Object> body) {

        Donor donor = new Donor();

        donor.setFullName((String) body.get("fullName"));
        donor.setAge(((Number) body.get("age")).intValue());
        donor.setGender((String) body.get("gender"));
        donor.setWeight(((Number) body.get("weight")).intValue());

        if (body.get("bloodGroupId") != null) {
            UUID bloodGroupId = UUID.fromString(
                    String.valueOf(body.get("bloodGroupId"))
            );

            donor.setBloodGroup(
                    groups.findById(bloodGroupId).orElseThrow()
            );
        }

        return donors.save(donor);
    }

    // Изменение донора: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/donors/{id}")
    public Donor donorUpdate(
            @PathVariable UUID id,
            @RequestBody Map<String, Object> body
    ) {

        Donor donor = donors.findById(id).orElseThrow();

        if (body.containsKey("fullName")) {
            donor.setFullName((String) body.get("fullName"));
        }

        if (body.containsKey("age")) {
            donor.setAge(((Number) body.get("age")).intValue());
        }

        if (body.containsKey("weight")) {
            donor.setWeight(((Number) body.get("weight")).intValue());
        }

        if (body.containsKey("bloodGroupId")) {
            Object value = body.get("bloodGroupId");
            if (value == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Выберите группу крови");
            }
            UUID bloodGroupId;
            try {
                bloodGroupId = UUID.fromString(String.valueOf(value));
            } catch (IllegalArgumentException exception) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Некорректная группа крови");
            }
            donor.setBloodGroup(groups.findById(bloodGroupId)
                    .filter(BloodGroup::isEnabled)
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.BAD_REQUEST, "Выбранная группа крови недоступна")));
        }

        if (body.containsKey("active")) {
            donor.setActive(
                    Boolean.parseBoolean(String.valueOf(body.get("active")))
            );
        }

        donor.setUpdatedAt(java.time.Instant.now());

        return donors.save(donor);
    }

    // Деактивация донора: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/donors/{id}")
    public void donorDelete(@PathVariable UUID id) {

        Donor donor = donors.findById(id).orElseThrow();

        donor.setActive(false);

        donors.save(donor);
    }

    // Просмотр партий крови: EDITOR и ADMIN

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    @GetMapping("/api/blood-batches")
    public List<BloodBatch> batchList() {
        return batches.findAll();
    }

    // Создание партии крови: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/blood-batches")
    public BloodBatch batchCreate(@jakarta.validation.Valid
                                  @RequestBody BloodBatchCreateRequest request) {
        return batchService.create(request);
    }

    // Изменение партии крови: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/blood-batches/{id}")
    public BloodBatch batchUpdate(
            @PathVariable UUID id,
            @RequestBody BloodBatch source
    ) {

        BloodBatch batch = batches.findById(id).orElseThrow();

        batch.setStatus(source.getStatus());
        batch.setTotalVolume(source.getTotalVolume());
        batch.setActive(source.isActive());

        return batches.save(batch);
    }

    // Деактивация партии крови: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/blood-batches/{id}")
    public void batchDelete(@PathVariable UUID id) {

        BloodBatch batch = batches.findById(id).orElseThrow();

        batch.setActive(false);

        batches.save(batch);
    }

    // Изменение осмотра: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/examinations/{id}")
    public MedicalExamination examUpdate(
            @PathVariable UUID id,
            @RequestBody MedicalExamination source
    ) {

        MedicalExamination exam = exams.findById(id).orElseThrow();

        exam.setAdmissionStatus(source.getAdmissionStatus());
        exam.setConclusion(source.getConclusion());
        exam.setBloodPressure(source.getBloodPressure());
        exam.setHemoglobin(source.getHemoglobin());

        return exams.save(exam);
    }

    // Удаление осмотра: только ADMIN

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/examinations/{id}")
    public void examDelete(@PathVariable UUID id) {
        exams.deleteById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/donations/{id}")
    public Donation donationUpdate(
            @PathVariable UUID id,
            @RequestBody Donation source
    ) {

        Donation donation = donations.findById(id).orElseThrow();

        donation.setBloodVolume(source.getBloodVolume());
        donation.setDonationType(source.getDonationType());
        donation.setResult(source.getResult());
        donation.setActive(source.isActive());

        return donations.save(donation);
    }


    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/donations/{id}")
    public void donationDelete(@PathVariable UUID id) {

        Donation donation = donations.findById(id).orElseThrow();

        donation.setActive(false);

        donations.save(donation);
    }
}
