package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddressRequest {

	@NotBlank
	@Size(max = 255)
	private String line1;

	@Size(max = 255)
	private String line2;

	@NotBlank
	@Size(max = 100)
	private String city;

	@NotBlank
	@Size(max = 100)
	private String state;

	@NotBlank
	@Size(max = 20)
	private String postalCode;

	@NotBlank
	@Size(max = 100)
	private String country;

}
