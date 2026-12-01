package com.cosmetics.inventory.user;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "auth_sessions", indexes = @Index(columnList = "email,last_seen"))
public class UserSessionEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 320)
	private String email;

	@Column(nullable = false)
	private Instant issuedAt;

	/** Last heartbeat; null once the session is signed out or replaced by a newer login. */
	private Instant lastSeen;

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public Instant getIssuedAt() {
		return issuedAt;
	}

	public void setIssuedAt(Instant issuedAt) {
		this.issuedAt = issuedAt;
	}

	public Instant getLastSeen() {
		return lastSeen;
	}

	public void setLastSeen(Instant lastSeen) {
		this.lastSeen = lastSeen;
	}
}
