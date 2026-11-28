package ru.mirea.blood.domain;
import jakarta.persistence.*;
import java.util.UUID;
@Entity
@Table(name = "tags")
public class Tag {
	@Id
	@GeneratedValue
	@Column(columnDefinition = "uuid")
	private UUID id;
	@Column(nullable = false, unique = true)
	private String name;
	public UUID getId() {
		return id;
	}
	public void setId(UUID id) {
		this.id = id;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
}
