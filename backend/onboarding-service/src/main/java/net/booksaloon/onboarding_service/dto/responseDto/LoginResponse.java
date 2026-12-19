package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class LoginResponse {

	/** Send it with every request as "Authorization: Bearer ...". */
	private final String accessToken;

	private final Instant accessTokenExpiresAt;

	/** Use it once to get new tokens when the access token expires. */
	private final String refreshToken;

	private final Instant refreshTokenExpiresAt;

	private final UserResponse user;

}
