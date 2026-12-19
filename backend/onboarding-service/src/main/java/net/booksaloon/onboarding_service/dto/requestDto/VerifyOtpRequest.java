package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VerifyOtpRequest {

	@NotNull
	@Pattern(regexp = SendOtpRequest.MOBILE_PATTERN, message = SendOtpRequest.MOBILE_MESSAGE)
	private String mobileNumber;

	@NotNull
	@Pattern(regexp = "[0-9]{4}", message = "must be 4 digits")
	private String otp;

}
