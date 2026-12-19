package net.booksaloon.onboarding_service.repository;

import jakarta.persistence.LockModeType;
import net.booksaloon.onboarding_service.entity.OtpCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface OtpCodeRepository extends JpaRepository<OtpCode, UUID> {

	/** Locked, so parallel guesses cannot get around the attempt limit. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<OtpCode> findFirstByMobileNumberOrderByCreatedAtDesc(String mobileNumber);

}
