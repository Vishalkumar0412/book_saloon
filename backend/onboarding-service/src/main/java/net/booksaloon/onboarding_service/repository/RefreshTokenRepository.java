package net.booksaloon.onboarding_service.repository;

import jakarta.persistence.LockModeType;
import net.booksaloon.onboarding_service.entity.RefreshToken;
import net.booksaloon.onboarding_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

	/** Locked, so the same token cannot be exchanged twice at the same moment. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<RefreshToken> findLockedById(UUID id);

	@Modifying(flushAutomatically = true)
	@Query("update RefreshToken t set t.revokedAt = :now where t.user = :user and t.revokedAt is null")
	void revokeAll(User user, Instant now);

}
