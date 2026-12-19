package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GoogleLoginRequest {

	/** The ID token (called "credential" in Google's web library), not the access token. */
	@NotBlank
	private String idToken;

}
