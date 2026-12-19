package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendOtpRequest {

	static final String MOBILE_PATTERN = "\\+[1-9][0-9]{9,14}";
	static final String MOBILE_MESSAGE = "must include the country code, e.g. +919876543210";

	@NotNull
	@Pattern(regexp = MOBILE_PATTERN, message = MOBILE_MESSAGE)
	private String mobileNumber;

}
