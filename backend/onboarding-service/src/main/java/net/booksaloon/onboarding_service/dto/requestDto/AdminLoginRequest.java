package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminLoginRequest {

	@NotBlank
	private String email;

	/** BCrypt uses at most 72 bytes. */
	@NotBlank
	@Size(max = 72)
	private String password;

}
