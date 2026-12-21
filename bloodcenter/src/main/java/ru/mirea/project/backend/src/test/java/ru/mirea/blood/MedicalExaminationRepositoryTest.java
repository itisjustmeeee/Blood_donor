package ru.mirea.blood;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.blood.domain.AppUser;
import ru.mirea.blood.domain.BloodBatch;
import ru.mirea.blood.domain.BloodGroup;
import ru.mirea.blood.domain.Donor;
import ru.mirea.blood.domain.Donation;
import ru.mirea.blood.domain.MedicalExamination;
import ru.mirea.blood.domain.MedicalExaminationAppointmentRequest;
import ru.mirea.blood.repository.DonorRepository;
import ru.mirea.blood.repository.BloodBatchRepository;
import ru.mirea.blood.repository.BloodGroupRepository;
import ru.mirea.blood.repository.DonationRepository;
import ru.mirea.blood.repository.MedicalExaminationAppointmentRequestRepository;
import ru.mirea.blood.repository.MedicalExaminationRepository;
import ru.mirea.blood.repository.UserRepository;

@DataJpaTest
@ActiveProfiles("test")
class MedicalExaminationRepositoryTest {
    @Autowired
    private UserRepository users;

    @Autowired
    private DonorRepository donors;

    @Autowired
    private MedicalExaminationAppointmentRequestRepository appointmentRequests;

    @Autowired
    private MedicalExaminationRepository examinations;

    @Autowired
    private BloodGroupRepository bloodGroups;

    @Autowired
    private BloodBatchRepository batches;

    @Autowired
    private DonationRepository donations;

    @Test
    void acceptedExaminationFromApprovedAppointmentAllowsItsDonor() {
        Donor donor = createDonor("donor@example.test");
        Donor anotherDonor = createDonor("other@example.test");
        MedicalExaminationAppointmentRequest appointment = newAppointment(donor);
        MedicalExaminationAppointmentRequest anotherAppointment = newAppointment(anotherDonor);

        MedicalExamination accepted = new MedicalExamination();
        accepted.setAppointmentRequest(appointment);
        accepted.setAdmissionStatus("accepted");
        examinations.saveAndFlush(accepted);

        MedicalExamination rejected = new MedicalExamination();
        rejected.setAppointmentRequest(anotherAppointment);
        rejected.setAdmissionStatus("rejected");
        examinations.saveAndFlush(rejected);

        assertTrue(examinations.existsAcceptedForDonor(donor.getId()));
        assertFalse(examinations.existsAcceptedForDonor(anotherDonor.getId()));
        assertEquals(
                List.of(accepted.getId()),
                examinations.findAllVisibleToDonor(donor.getUser().getId()).stream()
                        .map(MedicalExamination::getId)
                        .toList());
    }

    @Test
    void batchUsageCanBeSummedToEnforceItsVolumeLimit() {
        Donor donor = createDonor("batch-donor@example.test");
        BloodGroup group = new BloodGroup();
        group.setCode("A+");
        group.setName("A positive");
        BloodGroup savedGroup = bloodGroups.saveAndFlush(group);

        BloodBatch batch = new BloodBatch();
        batch.setBloodGroup(savedGroup);
        batch.setBatchNumber("BATCH-A-1");
        batch.setTotalVolume(600);
        batch.setStatus("available");
        BloodBatch savedBatch = batches.saveAndFlush(batch);

        MedicalExamination examination = new MedicalExamination();
        examination.setAppointmentRequest(newAppointment(donor));
        examination.setAdmissionStatus("accepted");
        MedicalExamination savedExamination = examinations.saveAndFlush(examination);

        Donation donation = new Donation();
        donation.setExamination(savedExamination);
        donation.setBatch(savedBatch);
        donation.setBloodVolume(450);
        donations.saveAndFlush(donation);

        assertEquals(450L, donations.sumBloodVolumeByBatchId(savedBatch.getId()));
    }

    private Donor createDonor(String email) {
        AppUser user = new AppUser();
        user.setUsername(email);
        user.setFullName("Test donor");
        user.setPasswordHash("test-hash");
        users.saveAndFlush(user);

        Donor donor = new Donor();
        donor.setUser(user);
        donor.setFullName("Test donor");
        donor.setEmail(email);
        donor.setAge(30);
        donor.setWeight(60);
        return donors.saveAndFlush(donor);
    }

    private MedicalExaminationAppointmentRequest newAppointment(Donor donor) {
        MedicalExaminationAppointmentRequest appointment =
                new MedicalExaminationAppointmentRequest();
        appointment.setDonor(donor);
        appointment.setRequestedDate(LocalDate.now());
        appointment.setStatus("approved");
        return appointmentRequests.saveAndFlush(appointment);
    }
}
