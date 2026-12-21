package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mirea.blood.domain.Donation;
import java.util.*;
public interface DonationRepository extends JpaRepository<Donation, UUID> {
    boolean existsByDonationRequest_Id(UUID donationRequestId);
    boolean existsByExamination_Id(UUID examinationId);

    @Query("select coalesce(sum(donation.bloodVolume), 0) "
            + "from Donation donation where donation.batch.id = :batchId "
            + "and donation.active = true")
    long sumBloodVolumeByBatchId(@Param("batchId") UUID batchId);

    @Override
    @EntityGraph(attributePaths = {
        "examination", "examination.request", "examination.request.donor",
        "examination.appointmentRequest", "examination.appointmentRequest.donor",
        "donationRequest", "donationRequest.donor", "batch"
    })
    List<Donation> findAll();

    @Query("""
        select distinct donation
        from Donation donation
        left join donation.examination examination
        left join examination.appointmentRequest appointment
        left join examination.request examRequest
        left join donation.donationRequest donationRequest
        where appointment.donor.user.id = :userId
           or examRequest.donor.user.id = :userId
           or donationRequest.donor.user.id = :userId
        """)
    @EntityGraph(attributePaths = {
        "examination", "examination.request", "examination.request.donor",
        "examination.appointmentRequest", "examination.appointmentRequest.donor",
        "donationRequest", "donationRequest.donor", "batch"
    })
    List<Donation> findAllVisibleToDonor(UUID userId);
}
