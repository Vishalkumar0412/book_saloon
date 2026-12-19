package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.Address;

@Getter
@AllArgsConstructor
public class AddressResponse {

	private final String line1;

	private final String line2;

	private final String city;

	private final String state;

	private final String postalCode;

	private final String country;

	public static AddressResponse from(Address address) {
		return new AddressResponse(address.getLine1(), address.getLine2(), address.getCity(), address.getState(),
				address.getPostalCode(), address.getCountry());
	}

}
