package ru.mirea.blood.domain;
import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;
@Entity
@Table(name = "blood_batch")
public class BloodBatch {
	@Id
	@GeneratedValue
	@Column(name = "api_id")
	private UUID id;
	@ManyToOne(optional = false)
	@JoinColumn(name = "blood_group_uuid", referencedColumnName = "api_id")
	private BloodGroup bloodGroup;
	@Column(name = "batch_number", nullable = false, unique = true)
	private String batchNumber;
	@Column(name = "preparation_date")
	private LocalDate preparationDate;
	@Column(name = "expiration_date")
	private LocalDate expirationDate;
	@Column(name = "total_volume")
	private int totalVolume;
	@Column(name = "status_text")
	private String status;
	private boolean active = true;
	@Column(name = "created_at")
	private Instant createdAt = Instant.now();
	@Column(name = "updated_at")
	private Instant updatedAt = Instant.now();
	@Version
	private long version;
	public UUID getId() {
		return id;
	}
	public void setId(UUID v) {
		id = v;
	}
	public BloodGroup getBloodGroup() {
		return bloodGroup;
	}
	public void setBloodGroup(BloodGroup v) {
		bloodGroup = v;
	}
	public String getBatchNumber() {
		return batchNumber;
	}
	public void setBatchNumber(String v) {
		batchNumber = v;
	}
	public LocalDate getPreparationDate() {
		return preparationDate;
	}
	public void setPreparationDate(LocalDate v) {
		preparationDate = v;
	}
	public LocalDate getExpirationDate() {
		return expirationDate;
	}
	public void setExpirationDate(LocalDate v) {
		expirationDate = v;
	}
	public int getTotalVolume() {
		return totalVolume;
	}
	public void setTotalVolume(int v) {
		totalVolume = v;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String v) {
		status = v;
	}
	public boolean isActive() {
		return active;
	}
	public void setActive(boolean v) {
		active = v;
	}
	public Instant getCreatedAt() {
		return createdAt;
	}
	public Instant getUpdatedAt() {
		return updatedAt;
	}
	public void setUpdatedAt(Instant v) {
		updatedAt = v;
	}
	public long getVersion() {
		return version;
	}
}