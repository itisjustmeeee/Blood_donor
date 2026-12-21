package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import ru.mirea.blood.domain.MedicalExamination;
import java.util.*;
public interface MedicalExaminationRepository extends JpaRepository<MedicalExamination, UUID> {
    boolean existsByAppointmentRequest_Id(UUID appointmentRequestId);

    @Query("""
        select case when count(examination) > 0 then true else false end
        from MedicalExamination examination
        left join examination.appointmentRequest appointment
        left join examination.request donationRequest
        where lower(examination.admissionStatus) = 'accepted'
          and (appointment.donor.id = :donorId or donationRequest.donor.id = :donorId)
        """)
    boolean existsAcceptedForDonor(UUID donorId);

    @Override
    @EntityGraph(attributePaths = {
        "request", "request.donor", "appointmentRequest", "appointmentRequest.donor", "doctor"
    })
    List<MedicalExamination> findAll();

    @Query("""
        select distinct examination
        from MedicalExamination examination
        left join examination.appointmentRequest appointment
        left join examination.request donationRequest
        where appointment.donor.user.id = :userId
           or donationRequest.donor.user.id = :userId
        """)
    @EntityGraph(attributePaths = {
        "request", "request.donor", "appointmentRequest", "appointmentRequest.donor", "doctor"
    })
    List<MedicalExamination> findAllVisibleToDonor(UUID userId);
}
