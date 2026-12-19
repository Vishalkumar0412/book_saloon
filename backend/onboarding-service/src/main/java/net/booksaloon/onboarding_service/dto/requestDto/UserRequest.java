package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.RoleName;

import java.util.Set;
import java.util.UUID;

/** At least an email or a mobile number is needed, because that is how the user logs in. */
@Getter
@Setter
public class UserRequest {

	@NotBlank
	@Size(max = 150)
	private String fullName;

	@Email
	@Size(max = 255)
	private String email;

	@Pattern(regexp = SendOtpRequest.MOBILE_PATTERN, message = SendOtpRequest.MOBILE_MESSAGE)
	private String mobileNumber;

	@NotEmpty
	private Set<@NotNull RoleName> roles;

	/** Required for staff, ignored for everyone else. */
	private UUID shopId;

}
