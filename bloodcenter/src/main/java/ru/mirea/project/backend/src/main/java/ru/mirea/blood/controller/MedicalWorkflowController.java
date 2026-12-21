package ru.mirea.blood.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import ru.mirea.blood.dto.DonationDto;
import ru.mirea.blood.dto.DonationRecordRequest;
import ru.mirea.blood.dto.MedicalExaminationAppointmentCreateRequest;
import ru.mirea.blood.dto.MedicalExaminationAppointmentDto;
import ru.mirea.blood.dto.MedicalExaminationDto;
import ru.mirea.blood.dto.MedicalExaminationRecordRequest;
import ru.mirea.blood.service.MedicalWorkflowService;

@RestController
@RequestMapping("/api")
public class MedicalWorkflowController {
    private final MedicalWorkflowService workflow;

    public MedicalWorkflowController(MedicalWorkflowService workflow) {
        this.workflow = workflow;
    }

    @GetMapping("/examination-requests")
    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    public List<MedicalExaminationAppointmentDto> listExaminationRequests() {
        return workflow.listAppointmentRequests();
    }

    @PostMapping("/examination-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DONOR')")
    public MedicalExaminationAppointmentDto createExaminationRequest(
            @Valid @RequestBody MedicalExaminationAppointmentCreateRequest request) {
        return workflow.createAppointmentRequest(request);
    }

    @PostMapping("/examination-requests/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public MedicalExaminationAppointmentDto approveExaminationRequest(
            @PathVariable UUID id) {
        return workflow.reviewAppointmentRequest(id, "approved", null);
    }

    @PostMapping("/examination-requests/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public MedicalExaminationAppointmentDto rejectExaminationRequest(
            @PathVariable UUID id) {
        return workflow.reviewAppointmentRequest(id, "rejected", null);
    }

    @GetMapping("/examinations")
    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    public List<MedicalExaminationDto> listExaminations() {
        return workflow.listExaminations();
    }

    @PostMapping("/examinations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public MedicalExaminationDto createExamination(
            @Valid @RequestBody MedicalExaminationRecordRequest request) {
        return workflow.createExamination(request);
    }

    @GetMapping("/donations")
    @PreAuthorize("hasAnyRole('DONOR', 'EDITOR', 'ADMIN')")
    public List<DonationDto> listDonations() {
        return workflow.listDonations();
    }

    @PostMapping("/donations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public DonationDto createDonation(@Valid @RequestBody DonationRecordRequest request) {
        return workflow.createDonation(request);
    }
}
