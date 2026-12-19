package net.booksaloon.onboarding_service.security;

import net.booksaloon.onboarding_service.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

/** Checks that an ID token was really issued by Google, for this app, and has not expired. */
@Slf4j
@Component
public class GoogleTokenVerifier {

	private static final String GOOGLE_KEYS_URL = "https://www.googleapis.com/oauth2/v3/certs";

	private static final Set<String> GOOGLE_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

	private final NimbusJwtDecoder decoder;

	public GoogleTokenVerifier(@Value("${app.google.client-id}") String clientId) {
		if (clientId.isBlank()) {
			log.warn("GOOGLE_CLIENT_ID is empty, so every Google login will be rejected");
		}
		decoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_KEYS_URL).build();
		decoder.setJwtValidator(validator(clientId));
	}

	public Jwt verify(String idToken) {
		try {
			return decoder.decode(idToken);
		}
		catch (BadJwtException ex) {
			log.debug("Google token rejected", ex);
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired Google token");
		}
		catch (JwtException ex) {
			log.error("Could not check a Google token", ex);
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google login is unavailable. Please try again later");
		}
	}

	static OAuth2TokenValidator<Jwt> validator(String clientId) {
		return new DelegatingOAuth2TokenValidator<>(
				new JwtTimestampValidator(),
				new JwtClaimValidator<Object>("iss", issuer -> GOOGLE_ISSUERS.contains(String.valueOf(issuer))),
				// Without this check, a token issued for any other app could be used to log in here.
				new JwtClaimValidator<Collection<String>>("aud", audience -> audience != null
						&& !clientId.isBlank() && audience.contains(clientId)));
	}

}
