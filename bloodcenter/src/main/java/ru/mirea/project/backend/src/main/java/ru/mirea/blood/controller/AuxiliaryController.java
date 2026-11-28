package ru.mirea.blood.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.domain.*;
import ru.mirea.blood.repository.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class AuxiliaryController {

    private final DonorRepository donors;
    private final BloodBatchRepository batches;
    private final MedicalExaminationRepository exams;
    private final DonationRepository donations;
    private final BloodGroupRepository groups;
    private final DonationRequestRepository requests;

    public AuxiliaryController(DonorRepository donors, BloodBatchRepository batches,
            MedicalExaminationRepository exams, DonationRepository donations,
            BloodGroupRepository groups, DonationRequestRepository requests) {
        this.donors = donors;
        this.batches = batches;
        this.exams = exams;
        this.donations = donations;
        this.groups = groups;
        this.requests = requests;
    }

    @GetMapping("/api/donors")
    public List<Donor> donorList() {
        return donors.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/donors")
    public Donor donorCreate(@RequestBody Map<String, Object> body) {
        Donor donor = new Donor();
        donor.setFullName((String) body.get("fullName"));
        donor.setAge(((Number) body.get("age")).intValue());
        donor.setGender((String) body.get("gender"));
        donor.setWeight(((Number) body.get("weight")).intValue());
        donor.setEmail((String) body.get("email"));
        if (body.get("bloodGroupId") != null) {
            donor.setBloodGroup(groups.findById(UUID.fromString(String.valueOf(body.get("bloodGroupId")))).orElse(null));
        }
        return donors.save(donor);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/donors/{id}")
    public Donor donorUpdate(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        Donor donor = donors.findById(id).orElseThrow();
        if (body.containsKey("fullName")) donor.setFullName((String) body.get("fullName"));
        if (body.containsKey("age")) donor.setAge(((Number) body.get("age")).intValue());
        if (body.containsKey("weight")) donor.setWeight(((Number) body.get("weight")).intValue());
        if (body.containsKey("active")) donor.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        donor.setUpdatedAt(java.time.Instant.now());
        return donors.save(donor);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/donors/{id}")
    public void donorDelete(@PathVariable UUID id) {
        Donor donor = donors.findById(id).orElseThrow();
        donor.setActive(false);
        donors.save(donor);
    }

    @GetMapping("/api/blood-batches")
    public List<BloodBatch> batchList() {
        return batches.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/blood-batches")
    public BloodBatch batchCreate(@RequestBody Map<String, Object> body) {
        BloodBatch batch = new BloodBatch();
        batch.setBatchNumber((String) body.get("batchNumber"));
        batch.setBloodGroup(groups.findById(UUID.fromString(String.valueOf(body.get("bloodGroupId")))).orElseThrow());
        batch.setPreparationDate(java.time.LocalDate.parse((String) body.get("preparationDate")));
        batch.setExpirationDate(java.time.LocalDate.parse((String) body.get("expirationDate")));
        batch.setTotalVolume(((Number) body.get("totalVolume")).intValue());
        batch.setStatus((String) body.get("status"));
        return batches.save(batch);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/blood-batches/{id}")
    public BloodBatch batchUpdate(@PathVariable UUID id, @RequestBody BloodBatch source) {
        BloodBatch batch = batches.findById(id).orElseThrow();
        batch.setStatus(source.getStatus());
        batch.setTotalVolume(source.getTotalVolume());
        batch.setActive(source.isActive());
        return batches.save(batch);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/blood-batches/{id}")
    public void batchDelete(@PathVariable UUID id) {
        BloodBatch batch = batches.findById(id).orElseThrow();
        batch.setActive(false);
        batches.save(batch);
    }

    @GetMapping("/api/examinations")
    public List<MedicalExamination> examList() {
        return exams.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/examinations")
    public MedicalExamination examCreate(@RequestBody Map<String, Object> body) {
        MedicalExamination exam = new MedicalExamination();
        exam.setRequest(requests.findById(UUID.fromString(String.valueOf(body.get("requestId")))).orElseThrow());
        exam.setExaminationDate(java.time.LocalDate.parse((String) body.get("examinationDate")));
        if (body.get("hemoglobin") != null) exam.setHemoglobin(new java.math.BigDecimal(String.valueOf(body.get("hemoglobin"))));
        exam.setBloodPressure((String) body.get("bloodPressure"));
        exam.setConclusion((String) body.get("conclusion"));
        exam.setAdmissionStatus((String) body.get("admissionStatus"));
        return exams.save(exam);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/examinations/{id}")
    public MedicalExamination examUpdate(@PathVariable UUID id, @RequestBody MedicalExamination source) {
        MedicalExamination exam = exams.findById(id).orElseThrow();
        exam.setAdmissionStatus(source.getAdmissionStatus());
        exam.setConclusion(source.getConclusion());
        exam.setBloodPressure(source.getBloodPressure());
        exam.setHemoglobin(source.getHemoglobin());
        return exams.save(exam);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/api/examinations/{id}")
    public void examDelete(@PathVariable UUID id) {
        exams.deleteById(id);
    }

    @GetMapping("/api/donations")
    public List<Donation> donationList() {
        return donations.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/donations")
    public Donation donationCreate(@RequestBody Map<String, Object> body) {
        Donation donation = new Donation();
        donation.setExamination(exams.findById(UUID.fromString(String.valueOf(body.get("examinationId")))).orElseThrow());
        donation.setBatch(batches.findById(UUID.fromString(String.valueOf(body.get("batchId")))).orElseThrow());
        donation.setDonationDate(java.time.LocalDate.parse((String) body.get("donationDate")));
        donation.setBloodVolume(((Number) body.get("bloodVolume")).intValue());
        donation.setDonationType((String) body.get("donationType"));
        donation.setResult((String) body.get("result"));
        return donations.save(donation);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/api/donations/{id}")
    public Donation donationUpdate(@PathVariable UUID id, @RequestBody Donation source) {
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
