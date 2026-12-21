package ru.mirea.blood.domain;
import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;
@Entity
@Table(name = "donation")
public class Donation {
	@Id
	@GeneratedValue
	@Column(name = "api_id")
	private UUID id;
	@OneToOne(optional = false)
	@JoinColumn(name = "examination_uuid", referencedColumnName = "api_id", unique = true)
	private MedicalExamination examination;
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "donation_request_uuid", unique = true)
	private DonationRequest donationRequest;
	@ManyToOne(optional = false)
	@JoinColumn(name = "batch_uuid", referencedColumnName = "api_id")
	private BloodBatch batch;
	@Column(name = "donation_date")
	private LocalDate donationDate;
	@Column(name = "blood_volume")
	private int bloodVolume;
	@Column(name = "donation_type_text")
	private String donationType;
	@Column(name = "result_text")
	private String result;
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
	public MedicalExamination getExamination() {
		return examination;
	}
	public void setExamination(MedicalExamination v) {
		examination = v;
	}
	public DonationRequest getDonationRequest() {
		return donationRequest;
	}
	public void setDonationRequest(DonationRequest donationRequest) {
		this.donationRequest = donationRequest;
	}
	public BloodBatch getBatch() {
		return batch;
	}
	public void setBatch(BloodBatch v) {
		batch = v;
	}
	public LocalDate getDonationDate() {
		return donationDate;
	}
	public void setDonationDate(LocalDate v) {
		donationDate = v;
	}
	public int getBloodVolume() {
		return bloodVolume;
	}
	public void setBloodVolume(int v) {
		bloodVolume = v;
	}
	public String getDonationType() {
		return donationType;
	}
	public void setDonationType(String v) {
		donationType = v;
	}
	public String getResult() {
		return result;
	}
	public void setResult(String v) {
		result = v;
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