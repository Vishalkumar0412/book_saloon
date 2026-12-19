package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.RoleName;

@Getter
@Setter
public class GoogleLoginRequest {

	/** The ID token (called "credential" in Google's web library), not the access token. */
	@NotBlank
	private String idToken;

	/** CUSTOMER, SHOP_OWNER or STAFF, see AuthService. */
	private RoleName role;

}
