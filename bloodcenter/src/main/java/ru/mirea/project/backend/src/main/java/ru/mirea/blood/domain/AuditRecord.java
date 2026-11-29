package ru.mirea.blood.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name = "audit_records")
public class AuditRecord {
	@Id
	@GeneratedValue
	@Column(columnDefinition = "uuid")
	private UUID id;
	@Column(name = "user_id")
	private UUID userId;
	@Column(name = "entity_uuid")
	private UUID entityUuid;

	@Column(name = "correlation_id", length = 100)
	private String correlationId;

	@Column(name = "event_type", nullable = false, length = 50)
	private String eventType;

	@Column(name = "entity_type", nullable = false, length = 100)
	private String entityType;

	@Column(name = "description", length = 1000)
	private String description;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	@PrePersist
	public void onCreate() {
    	if (createdAt == null) {
        	createdAt = Instant.now();
    	}
	}
	public UUID getId() {
		return id;
	}
	public String getCorrelationId() {
		return correlationId;
	}
	public void setCorrelationId(String v) {
		correlationId = v;
	}
	public UUID getUserId() {
		return userId;
	}
	public void setUserId(UUID v) {
		userId = v;
	}
	public String getEventType() {
		return eventType;
	}
	public void setEventType(String v) {
		eventType = v;
	}
	public String getEntityType() {
		return entityType;
	}
	public void setEntityType(String v) {
		entityType = v;
	}
	public UUID getEntityUuid() {
		return entityUuid;
	}
	public void setEntityUuid(UUID v) {
		entityUuid = v;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String v) {
		description = v;
	}
	public Instant getCreatedAt() {
		return createdAt;
	}
}
