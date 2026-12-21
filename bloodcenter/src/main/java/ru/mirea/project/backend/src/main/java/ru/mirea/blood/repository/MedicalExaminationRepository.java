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
        where lower(examination.admissionStatus) = 'accepted'
          and examination.appointmentRequest.donor.id = :donorId
        """)
    boolean existsAcceptedViaAppointmentForDonor(UUID donorId);

    @Query("""
        select case when count(examination) > 0 then true else false end
        from MedicalExamination examination
        where lower(examination.admissionStatus) = 'accepted'
          and examination.request.donor.id = :donorId
        """)
    boolean existsAcceptedViaDonationRequestForDonor(UUID donorId);

    default boolean existsAcceptedForDonor(UUID donorId) {
        return existsAcceptedViaAppointmentForDonor(donorId)
                || existsAcceptedViaDonationRequestForDonor(donorId);
    }

    @Override
    @EntityGraph(attributePaths = {
        "request", "request.donor", "appointmentRequest", "appointmentRequest.donor", "doctor"
    })
    List<MedicalExamination> findAll();

    @Query("""
        select distinct examination
        from MedicalExamination examination
        left join examination.appointmentRequest appointment
        left join appointment.donor appointmentDonor
        left join appointmentDonor.user appointmentUser
        left join examination.request donationRequest
        left join donationRequest.donor requestDonor
        left join requestDonor.user requestUser
        where appointmentUser.id = :userId
           or requestUser.id = :userId
        """)
    @EntityGraph(attributePaths = {
        "request", "request.donor", "appointmentRequest", "appointmentRequest.donor", "doctor"
    })
    List<MedicalExamination> findAllVisibleToDonor(UUID userId);
}
