package ru.mirea.blood.service;

import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.blood.domain.BloodBatch;
import ru.mirea.blood.domain.BloodGroup;
import ru.mirea.blood.dto.BloodBatchCreateRequest;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.repository.BloodBatchRepository;
import ru.mirea.blood.repository.BloodGroupRepository;

@Service
@Transactional
public class BloodBatchService {
    private final BloodBatchRepository batches;
    private final BloodGroupRepository groups;

    public BloodBatchService(BloodBatchRepository batches, BloodGroupRepository groups) {
        this.batches = batches;
        this.groups = groups;
    }

    public BloodBatch create(BloodBatchCreateRequest request) {
        String batchNumber = request.batchNumber().trim();
        if (batches.existsByBatchNumber(batchNumber)) {
            throw new ApiException(HttpStatus.CONFLICT, "Номер партии уже используется");
        }
        if (!request.expirationDate().isAfter(request.preparationDate())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Срок годности партии должен быть позже даты заготовки");
        }
        BloodGroup group = groups.findById(request.bloodGroupId())
                .filter(BloodGroup::isEnabled)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST, "Выбранная группа крови недоступна"));

        BloodBatch batch = new BloodBatch();
        batch.setBatchNumber(batchNumber);
        batch.setBloodGroup(group);
        batch.setPreparationDate(request.preparationDate());
        batch.setExpirationDate(request.expirationDate());
        batch.setTotalVolume(request.totalVolume());
        batch.setStatus("available");
        batch.setActive(true);
        batch.setUpdatedAt(Instant.now());
        return batches.save(batch);
    }
}
