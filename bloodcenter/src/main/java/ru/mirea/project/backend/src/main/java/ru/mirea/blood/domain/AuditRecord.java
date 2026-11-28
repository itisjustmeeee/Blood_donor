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
	@Column(name = "correlation_id")
	private String correlationId;
	@Column(name = "user_id")
	private UUID userId;
	@Column(name = "event_type", nullable = false)
	private String eventType;
	@Column(name = "entity_type", nullable = false)
	private String entityType;
	@Column(name = "entity_uuid")
	private UUID entityUuid;
	private String description;
	@Column(name = "created_at")
	private Instant createdAt = Instant.now();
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
