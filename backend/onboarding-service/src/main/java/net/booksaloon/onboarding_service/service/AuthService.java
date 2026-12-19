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
 * Logs users in. The first login with a new Google account or mobile number creates the account. A
 * user can have several roles: logging in as CUSTOMER or SHOP_OWNER adds that role if it is missing.
 * STAFF must be added by a shop owner or an admin first. Admins are created in the database and log
 * in with a password.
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

	/** A null role adds nothing, except that a new account becomes a CUSTOMER. */
	@Transactional
	public LoginResponse loginWithGoogle(String idToken, RoleName role) {
		checkNotAdmin(role);
		Jwt google = googleTokenVerifier.verify(idToken);
		// Accounts are matched by email, so an unverified one could be used to take over someone's account.
		if (!Boolean.TRUE.equals(google.getClaimAsBoolean("email_verified"))) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Please verify your email with Google first");
		}
		return login(userRepository.findByGoogleIdAndStatusNot(google.getSubject(), UserStatus.DELETED)
				.orElseGet(() -> linkOrCreate(google, role)), role);
	}

	/** A null role adds nothing, except that a new account becomes a CUSTOMER. */
	// noRollbackFor: a wrong OTP must still be counted, see OtpService.verify.
	@Transactional(noRollbackFor = ApiException.class)
	public LoginResponse loginWithOtp(String mobileNumber, String otp, RoleName role) {
		checkNotAdmin(role);
		otpService.verify(mobileNumber, otp);
		return login(userRepository
				.findByMobileNumberAndMobileVerifiedTrueAndStatusNot(mobileNumber, UserStatus.DELETED)
				.orElseGet(() -> linkOrCreate(mobileNumber, role)), role);
	}

	@Transactional
	public LoginResponse loginAdmin(String email, String password) {
		return login(userRepository.findByEmailIgnoreCaseAndStatusNot(email, UserStatus.DELETED)
				.filter(user -> user.hasRole(RoleName.ADMIN) && user.getPasswordHash() != null
						&& passwordEncoder.matches(password, user.getPasswordHash()))
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password")), RoleName.ADMIN);
	}

	private LoginResponse login(User user, RoleName role) {
		if (user.getStatus() != UserStatus.ACTIVE) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Your account is suspended");
		}
		addMissingRole(user, role);
		auditLogRepository.save(new AuditLog(user.getId().toString(), AuditAction.LOGIN, "User", user.getId(), null));
		return tokenService.issue(user);
	}

	/**
	 * The email may belong to a user who has never logged in, e.g. staff added by a shop owner. Anyone
	 * who has logged in before is not linked, because they may have entered an email that is not theirs.
	 */
	private User linkOrCreate(Jwt google, RoleName role) {
		String email = google.getClaimAsString("email");
		User user = userRepository.findByEmailIgnoreCaseAndStatusNot(email, UserStatus.DELETED).orElse(null);
		if (user == null) {
			String name = google.getClaimAsString("name");
			user = newUser(role);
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
	private User linkOrCreate(String mobileNumber, RoleName role) {
		User user = userRepository
				.findFirstByMobileNumberAndMobileVerifiedFalseAndGoogleIdIsNullAndPasswordHashIsNullAndStatusNotOrderByCreatedAt(
						mobileNumber, UserStatus.DELETED)
				.orElseGet(() -> newUser(role));
		user.setMobileNumber(mobileNumber);
		user.setMobileVerified(true);
		return userRepository.save(user);
	}

	private static void checkNotAdmin(RoleName role) {
		if (role == RoleName.ADMIN) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Admins log in with email and password");
		}
	}

	/** The role itself is added in addMissingRole. */
	private static User newUser(RoleName role) {
		if (role == RoleName.STAFF) {
			throw notStaff();
		}
		return new User();
	}

	private void addMissingRole(User user, RoleName role) {
		if (role == null && user.getRoles().isEmpty()) {
			role = RoleName.CUSTOMER;
		}
		if (role == null || user.hasRole(role)) {
			return;
		}
		// Anyone may become a customer or a shop owner, but nobody can make themselves staff or admin.
		if (role != RoleName.CUSTOMER && role != RoleName.SHOP_OWNER) {
			throw notStaff();
		}
		user.addRole(roleRepository.findByName(role).orElseThrow());
	}

	private static ApiException notStaff() {
		return new ApiException(HttpStatus.FORBIDDEN, "You are not staff of any shop. Ask the shop owner to add you");
	}

}
