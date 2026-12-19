package net.booksaloon.onboarding_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/** A login code sent to a mobile number. Only its BCrypt hash is stored. */
@Getter
@Setter
@Entity
@EntityListeners({ AuditingEntityListener.class, PreventRemovalListener.class })
@Table(name = "otp_codes")
public class OtpCode {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, length = 20)
	private String mobileNumber;

	@Column(nullable = false, length = 100)
	private String codeHash;

	/** Number of wrong guesses. */
	@Column(nullable = false)
	private int attempts;

	@Column(nullable = false)
	private Instant expiresAt;

	private Instant usedAt;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

}
