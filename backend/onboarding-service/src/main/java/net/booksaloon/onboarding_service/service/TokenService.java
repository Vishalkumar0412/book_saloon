package net.booksaloon.onboarding_service.service;

import net.booksaloon.onboarding_service.dto.responseDto.LoginResponse;
import net.booksaloon.onboarding_service.dto.responseDto.UserResponse;
import net.booksaloon.onboarding_service.entity.RefreshToken;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.exception.ApiException;
import net.booksaloon.onboarding_service.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class TokenService {

	private final RefreshTokenRepository refreshTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtEncoder jwtEncoder;
	private final Duration accessTokenLifetime;
	private final Duration refreshTokenLifetime;
	private final SecureRandom random = new SecureRandom();

	public TokenService(RefreshTokenRepository refreshTokenRepository, PasswordEncoder passwordEncoder,
			JwtEncoder jwtEncoder, @Value("${app.jwt.access-token-lifetime}") Duration accessTokenLifetime,
			@Value("${app.jwt.refresh-token-lifetime}") Duration refreshTokenLifetime) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtEncoder = jwtEncoder;
		this.accessTokenLifetime = accessTokenLifetime;
		this.refreshTokenLifetime = refreshTokenLifetime;
	}

	/** Creates a new access token and refresh token for the user. */
	@Transactional
	public LoginResponse issue(User user) {
		Instant now = Instant.now();

		Instant accessExpiresAt = now.plus(accessTokenLifetime);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(user.getId().toString())
				.issuedAt(now)
				.expiresAt(accessExpiresAt)
				.build();
		String accessToken = jwtEncoder
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();

		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		RefreshToken refreshToken = new RefreshToken();
		refreshToken.setUser(user);
		refreshToken.setTokenHash(passwordEncoder.encode(secret));
		refreshToken.setExpiresAt(now.plus(refreshTokenLifetime));
		refreshTokenRepository.save(refreshToken);

		return new LoginResponse(accessToken, accessExpiresAt, refreshToken.getId() + "." + secret,
				refreshToken.getExpiresAt(), UserResponse.from(user));
	}

	/** Exchanges a refresh token for new tokens. Each refresh token works only once. */
	// noRollbackFor: otherwise the exception would undo revokeAll.
	@Transactional(noRollbackFor = ApiException.class)
	public LoginResponse refresh(String token) {
		Instant now = Instant.now();
		RefreshToken stored = find(token);
		User user = stored.getUser();
		if (stored.getRevokedAt() != null) {
			// A used token came back, so it may have been stolen: log the user out everywhere.
			refreshTokenRepository.revokeAll(user, now);
			throw loginAgain();
		}
		if (stored.getExpiresAt().isBefore(now) || user.getStatus() != UserStatus.ACTIVE) {
			throw loginAgain();
		}
		stored.setRevokedAt(now);
		return issue(user);
	}

	private RefreshToken find(String token) {
		String[] parts = token.split("\\.", 2);
		UUID id;
		try {
			id = UUID.fromString(parts[0]);
		}
		catch (IllegalArgumentException ex) {
			throw loginAgain();
		}
		// 43 is the length of the secret; BCrypt does not accept very long input.
		if (parts.length != 2 || parts[1].length() != 43) {
			throw loginAgain();
		}
		return refreshTokenRepository.findLockedById(id)
				.filter(found -> passwordEncoder.matches(parts[1], found.getTokenHash()))
				.orElseThrow(TokenService::loginAgain);
	}

	private static ApiException loginAgain() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "Please log in again");
	}

}
