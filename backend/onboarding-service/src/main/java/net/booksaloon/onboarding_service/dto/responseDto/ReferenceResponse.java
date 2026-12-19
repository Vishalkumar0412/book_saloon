package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.entity.User;

import java.util.UUID;

/** A short link to another record. */
@Getter
@AllArgsConstructor
public class ReferenceResponse {

	private final UUID id;

	private final String name;

	public static ReferenceResponse from(Shop shop) {
		return shop == null ? null : new ReferenceResponse(shop.getId(), shop.getName());
	}

	/** Someone who signed up with a mobile number may have no name yet. */
	public static ReferenceResponse from(User user) {
		String name = user.getFullName() != null ? user.getFullName()
				: user.getMobileNumber() != null ? user.getMobileNumber() : user.getEmail();
		return new ReferenceResponse(user.getId(), name);
	}

}
