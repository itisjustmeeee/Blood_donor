package ru.mirea.blood.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.MedicalExaminationAppointmentRequest;

public interface MedicalExaminationAppointmentRequestRepository
        extends JpaRepository<MedicalExaminationAppointmentRequest, UUID> {
    @Override
    @EntityGraph(attributePaths = {"donor", "reviewedBy"})
    List<MedicalExaminationAppointmentRequest> findAll();

    @EntityGraph(attributePaths = {"donor", "reviewedBy"})
    List<MedicalExaminationAppointmentRequest> findAllByDonor_User_Id(UUID userId);
}
