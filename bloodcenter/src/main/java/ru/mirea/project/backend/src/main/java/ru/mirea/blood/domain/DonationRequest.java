package ru.mirea.blood.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "donation_request")
public class DonationRequest {
	@Id
	@GeneratedValue
	@Column(name = "api_id")
	private UUID id;

	@Column(name = "external_code", nullable = false, unique = true)
	private String externalCode;
	@ManyToOne(optional = false)
	@JoinColumn(name = "donor_uuid", referencedColumnName = "api_id")
	private Donor donor;
	@Column(name = "donation_date", nullable = false)
	private LocalDate donationDate;
	@Column(nullable = false)
	private String status = "created";
	private boolean urgent;
	@Column(name = "priority_score")
	private int priorityScore;
	@Column(name = "blood_volume_goal")
	private int bloodVolumeGoal = 450;
	private String description;
	private boolean archived;
	@Column(name = "created_at")
	private Instant createdAt = Instant.now();
	@Column(name = "updated_at")
	private Instant updatedAt = Instant.now();
	@Version
	private long version;

	@ManyToMany
	@JoinTable(name = "donation_request_tags", joinColumns = @JoinColumn(name = "request_id"), inverseJoinColumns = @JoinColumn(name = "tag_id"))
	private Set<Tag> tags = new HashSet<>();

	public UUID getId() {
		return id;
	}
	public void setId(UUID id) {
		this.id = id;
	}
	public String getExternalCode() {
		return externalCode;
	}
	public void setExternalCode(String externalCode) {
		this.externalCode = externalCode;
	}
	public Donor getDonor() {
		return donor;
	}
	public void setDonor(Donor donor) {
		this.donor = donor;
	}
	public LocalDate getDonationDate() {
		return donationDate;
	}
	public void setDonationDate(LocalDate donationDate) {
		this.donationDate = donationDate;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public boolean isUrgent() {
		return urgent;
	}
	public void setUrgent(boolean urgent) {
		this.urgent = urgent;
	}
	public int getPriorityScore() {
		return priorityScore;
	}
	public void setPriorityScore(int priorityScore) {
		this.priorityScore = priorityScore;
	}
	public int getBloodVolumeGoal() {
		return bloodVolumeGoal;
	}
	public void setBloodVolumeGoal(int bloodVolumeGoal) {
		this.bloodVolumeGoal = bloodVolumeGoal;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public boolean isArchived() {
		return archived;
	}
	public void setArchived(boolean archived) {
		this.archived = archived;
	}
	public Instant getCreatedAt() {
		return createdAt;
	}
	public Instant getUpdatedAt() {
		return updatedAt;
	}
	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
	public long getVersion() {
		return version;
	}
	public Set<Tag> getTags() {
		return tags;
	}
	public void setTags(Set<Tag> tags) {
		this.tags = tags;
	}

	public String calculatedPriority() {
		if (archived)
			return "ARCHIVED";
		if (urgent)
			return "HIGH";
		if (priorityScore >= 70)
			return "MEDIUM";
		return "NORMAL";
	}
}