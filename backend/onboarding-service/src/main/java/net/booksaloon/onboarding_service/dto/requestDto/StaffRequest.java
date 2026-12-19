package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** The staff member logs in with this email (Google) or mobile number (OTP), so at least one is needed. */
@Getter
@Setter
public class StaffRequest {

	@NotBlank
	@Size(max = 150)
	private String fullName;

	@Email
	@Size(max = 255)
	private String email;

	@Pattern(regexp = SendOtpRequest.MOBILE_PATTERN, message = SendOtpRequest.MOBILE_MESSAGE)
	private String mobileNumber;

}
