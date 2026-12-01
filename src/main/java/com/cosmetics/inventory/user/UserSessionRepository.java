package com.cosmetics.inventory.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserSessionRepository extends JpaRepository<UserSessionEntity, Long> {
	@Query("select count(s) > 0 from UserSessionEntity s where s.id = :id and lower(s.email) = lower(:email) and s.lastSeen is not null")
	boolean isActive(@Param("id") long id, @Param("email") String email);

	@Modifying
	@Query("update UserSessionEntity s set s.lastSeen = null where lower(s.email) = lower(:email)")
	int revokeAll(@Param("email") String email);

	@Modifying
	@Query("update UserSessionEntity s set s.lastSeen = null where s.id = :id")
	int revoke(@Param("id") long id);
}
