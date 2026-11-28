package ru.mirea.blood.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.blood.domain.MedicalExamination;
import java.util.*;
public interface MedicalExaminationRepository extends JpaRepository<MedicalExamination, UUID> {
}
