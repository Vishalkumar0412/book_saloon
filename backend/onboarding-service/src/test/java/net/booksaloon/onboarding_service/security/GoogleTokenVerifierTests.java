package net.booksaloon.onboarding_service.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleTokenVerifierTests {

	private static final String CLIENT_ID = "our-app";
	private static final String GOOGLE = "https://accounts.google.com";

	@Test
	void acceptsOnlyUnexpiredGoogleTokensForThisApp() {
		Instant later = Instant.now().plusSeconds(600);

		assertThat(isValid(CLIENT_ID, GOOGLE, CLIENT_ID, later)).isTrue();
		assertThat(isValid(CLIENT_ID, GOOGLE, "another-app", later)).isFalse();
		assertThat(isValid(CLIENT_ID, "https://evil.example.com", CLIENT_ID, later)).isFalse();
		assertThat(isValid(CLIENT_ID, GOOGLE, CLIENT_ID, Instant.now().minusSeconds(600))).isFalse();
		assertThat(isValid("", GOOGLE, "", later)).isFalse();
	}

	private static boolean isValid(String clientId, String issuer, String audience, Instant expiresAt) {
		Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256")
				.issuer(issuer)
				.audience(List.of(audience))
				.issuedAt(expiresAt.minusSeconds(3600))
				.expiresAt(expiresAt)
				.build();
		return !GoogleTokenVerifier.validator(clientId).validate(jwt).hasErrors();
	}

}
