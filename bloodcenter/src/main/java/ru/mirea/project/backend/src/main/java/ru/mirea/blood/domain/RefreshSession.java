package ru.mirea.blood.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name = "refresh_sessions")
public class RefreshSession {
	@Id
	@GeneratedValue
	@Column(columnDefinition = "uuid")
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private AppUser user;
	@Column(name = "token_hash", nullable = false, unique = true)
	private String tokenHash;
	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;
	private boolean revoked;
	@Column(name = "created_at")
	private Instant createdAt = Instant.now();
	public UUID getId() {
		return id;
	}
	public AppUser getUser() {
		return user;
	}
	public void setUser(AppUser u) {
		user = u;
	}
	public String getTokenHash() {
		return tokenHash;
	}
	public void setTokenHash(String v) {
		tokenHash = v;
	}
	public Instant getExpiresAt() {
		return expiresAt;
	}
	public void setExpiresAt(Instant v) {
		expiresAt = v;
	}
	public boolean isRevoked() {
		return revoked;
	}
	public void setRevoked(boolean v) {
		revoked = v;
	}
	public Instant getCreatedAt() {
		return createdAt;
	}
}
