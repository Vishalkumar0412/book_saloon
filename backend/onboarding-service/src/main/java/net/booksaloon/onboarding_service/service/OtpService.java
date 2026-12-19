package net.booksaloon.onboarding_service.service;

import net.booksaloon.onboarding_service.entity.OtpCode;
import net.booksaloon.onboarding_service.exception.ApiException;
import net.booksaloon.onboarding_service.repository.OtpCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class OtpService {

	private static final Duration LIFETIME = Duration.ofMinutes(5);
	private static final int MAX_ATTEMPTS = 5;

	private final OtpCodeRepository otpCodeRepository;
	private final PasswordEncoder passwordEncoder;
	private final String dummyCode;

	public OtpService(OtpCodeRepository otpCodeRepository, PasswordEncoder passwordEncoder,
			@Value("${app.otp.dummy-code}") String dummyCode) {
		this.otpCodeRepository = otpCodeRepository;
		this.passwordEncoder = passwordEncoder;
		this.dummyCode = dummyCode;
	}

	/**
	 * Dummy: no SMS is sent and the code is always the same, so anyone could log in as any number.
	 * That is why it works only where app.otp.dummy-code is set (the dev profile). For real use,
	 * generate a random code here, send it by SMS, and limit how often a number can request one.
	 */
	@Transactional
	public void send(String mobileNumber) {
		if (dummyCode.isBlank()) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OTP login is not available yet");
		}
		OtpCode otp = new OtpCode();
		otp.setMobileNumber(mobileNumber);
		otp.setCodeHash(passwordEncoder.encode(dummyCode));
		otp.setExpiresAt(Instant.now().plus(LIFETIME));
		otpCodeRepository.save(otp);
	}

	/** Only the latest code for a number is valid, and only once. */
	// noRollbackFor: otherwise the exception would undo the attempt count.
	@Transactional(noRollbackFor = ApiException.class)
	public void verify(String mobileNumber, String code) {
		Instant now = Instant.now();
		OtpCode otp = otpCodeRepository.findFirstByMobileNumberOrderByCreatedAtDesc(mobileNumber)
				.filter(found -> found.getUsedAt() == null && found.getExpiresAt().isAfter(now)
						&& found.getAttempts() < MAX_ATTEMPTS)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please request a new OTP"));
		if (!passwordEncoder.matches(code, otp.getCodeHash())) {
			otp.setAttempts(otp.getAttempts() + 1);
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Wrong OTP");
		}
		otp.setUsedAt(now);
	}

}
