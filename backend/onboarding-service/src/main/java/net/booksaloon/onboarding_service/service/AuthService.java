package net.booksaloon.onboarding_service.service;

import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.dto.responseDto.LoginResponse;
import net.booksaloon.onboarding_service.entity.AuditLog;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.AuditAction;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.exception.ApiException;
import net.booksaloon.onboarding_service.repository.AuditLogRepository;
import net.booksaloon.onboarding_service.repository.RoleRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import net.booksaloon.onboarding_service.security.GoogleTokenVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logs users in. The first login with a new Google account or mobile number creates a CUSTOMER.
 * Admins cannot sign up: they are created in the database and log in with a password.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

	private final GoogleTokenVerifier googleTokenVerifier;
	private final OtpService otpService;
	private final TokenService tokenService;
	private final PasswordEncoder passwordEncoder;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final AuditLogRepository auditLogRepository;

	@Transactional
	public LoginResponse loginWithGoogle(String idToken) {
		Jwt google = googleTokenVerifier.verify(idToken);
		// Accounts are matched by email, so an unverified one could be used to take over someone's account.
		if (!Boolean.TRUE.equals(google.getClaimAsBoolean("email_verified"))) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Please verify your email with Google first");
		}
		return login(userRepository.findByGoogleIdAndStatusNot(google.getSubject(), UserStatus.DELETED)
				.orElseGet(() -> linkOrCreate(google)));
	}

	// noRollbackFor: a wrong OTP must still be counted, see OtpService.verify.
	@Transactional(noRollbackFor = ApiException.class)
	public LoginResponse loginWithOtp(String mobileNumber, String otp) {
		otpService.verify(mobileNumber, otp);
		return login(userRepository
				.findByMobileNumberAndMobileVerifiedTrueAndStatusNot(mobileNumber, UserStatus.DELETED)
				.orElseGet(() -> linkOrCreate(mobileNumber)));
	}

	@Transactional
	public LoginResponse loginAdmin(String email, String password) {
		return login(userRepository.findByEmailIgnoreCaseAndStatusNot(email, UserStatus.DELETED)
				.filter(user -> user.getRole().getName() == RoleName.ADMIN && user.getPasswordHash() != null
						&& passwordEncoder.matches(password, user.getPasswordHash()))
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password")));
	}

	private LoginResponse login(User user) {
		if (user.getStatus() != UserStatus.ACTIVE) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Your account is suspended");
		}
		auditLogRepository.save(new AuditLog(user.getId().toString(), AuditAction.LOGIN, "User", user.getId(), null));
		return tokenService.issue(user);
	}

	/**
	 * The email may belong to a user who has never logged in, e.g. staff added by a shop owner. Anyone
	 * who has logged in before is not linked, because they may have entered an email that is not theirs.
	 */
	private User linkOrCreate(Jwt google) {
		String email = google.getClaimAsString("email");
		User user = userRepository.findByEmailIgnoreCaseAndStatusNot(email, UserStatus.DELETED).orElse(null);
		if (user == null) {
			String name = google.getClaimAsString("name");
			user = newCustomer();
			user.setEmail(email);
			user.setFullName(name == null || name.isBlank() ? email : name);
		}
		else if (user.getGoogleId() != null || user.isMobileVerified() || user.getPasswordHash() != null) {
			throw new ApiException(HttpStatus.CONFLICT, "This email is already used by another account");
		}
		user.setGoogleId(google.getSubject());
		user.setEmailVerified(true);
		return userRepository.save(user);
	}

	/** Like the email case above: links only a user who has never logged in. */
	private User linkOrCreate(String mobileNumber) {
		User user = userRepository
				.findFirstByMobileNumberAndMobileVerifiedFalseAndGoogleIdIsNullAndPasswordHashIsNullAndStatusNotOrderByCreatedAt(
						mobileNumber, UserStatus.DELETED)
				.orElseGet(this::newCustomer);
		user.setMobileNumber(mobileNumber);
		user.setMobileVerified(true);
		return userRepository.save(user);
	}

	private User newCustomer() {
		User user = new User();
		user.setRole(roleRepository.findByName(RoleName.CUSTOMER).orElseThrow());
		return user;
	}

}
