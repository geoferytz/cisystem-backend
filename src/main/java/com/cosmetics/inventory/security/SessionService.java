package com.cosmetics.inventory.security;

import com.cosmetics.inventory.user.UserSessionEntity;
import com.cosmetics.inventory.user.UserSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Tracks one active session per account: a new login or logout ends every other session. */
@Service
public class SessionService {
	private final UserSessionRepository sessions;

	public SessionService(UserSessionRepository sessions) {
		this.sessions = sessions;
	}

	@Transactional
	public long start(String email) {
		sessions.revokeAll(email);
		UserSessionEntity s = new UserSessionEntity();
		s.setEmail(email);
		s.setIssuedAt(Instant.now());
		s.setLastSeen(s.getIssuedAt());
		return sessions.save(s).getId();
	}

	public boolean isActive(long id, String email) {
		return sessions.isActive(id, email);
	}

	@Transactional
	public void revoke(long id) {
		sessions.revoke(id);
	}
}
