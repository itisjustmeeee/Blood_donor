package ru.mirea.blood.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
@Entity
@Table(name = "medical_examination")
public class MedicalExamination {
	@Id
	@GeneratedValue
	@Column(name = "api_id")
	private UUID id;
	@OneToOne
	@JoinColumn(name = "request_uuid", referencedColumnName = "api_id", unique = true)
	private DonationRequest request;
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "appointment_request_uuid", unique = true)
	private MedicalExaminationAppointmentRequest appointmentRequest;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "doctor_uuid", referencedColumnName = "id")
		private Doctor doctor;
	@Column(name = "examination_date")
	private LocalDate examinationDate;
	private BigDecimal hemoglobin;
	@Column(name = "blood_pressure")
	private String bloodPressure;
	private String conclusion;
	@Column(name = "admission_status_text")
	private String admissionStatus = "pending";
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
	public DonationRequest getRequest() {
		return request;
	}
	public void setRequest(DonationRequest v) {
		request = v;
	}
	public MedicalExaminationAppointmentRequest getAppointmentRequest() {
		return appointmentRequest;
	}
	public void setAppointmentRequest(MedicalExaminationAppointmentRequest appointmentRequest) {
		this.appointmentRequest = appointmentRequest;
	}
	public Doctor getDoctor() {
    	return doctor;
	}
	public void setDoctor(Doctor doctor) {
    	this.doctor = doctor;
	}
	public LocalDate getExaminationDate() {
		return examinationDate;
	}
	public void setExaminationDate(LocalDate v) {
		examinationDate = v;
	}
	public BigDecimal getHemoglobin() {
		return hemoglobin;
	}
	public void setHemoglobin(BigDecimal v) {
		hemoglobin = v;
	}
	public String getBloodPressure() {
		return bloodPressure;
	}
	public void setBloodPressure(String v) {
		bloodPressure = v;
	}
	public String getConclusion() {
		return conclusion;
	}
	public void setConclusion(String v) {
		conclusion = v;
	}
	public String getAdmissionStatus() {
		return admissionStatus;
	}
	public void setAdmissionStatus(String v) {
		admissionStatus = v;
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