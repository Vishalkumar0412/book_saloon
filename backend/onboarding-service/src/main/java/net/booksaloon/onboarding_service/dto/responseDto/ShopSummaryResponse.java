package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.ShopType;

import java.time.Instant;
import java.util.UUID;

/** A shop in a list. */
@Getter
@AllArgsConstructor
public class ShopSummaryResponse {

	private final UUID id;

	private final String name;

	private final ShopCategory category;

	private final ShopType shopType;

	private final ShopStatus status;

	private final Boolean isOpen;

	private final String city;

	private final String contactNumber;

	private final ReferenceResponse owner;

	private final Instant createdAt;

	public static ShopSummaryResponse from(Shop shop) {
		return new ShopSummaryResponse(shop.getId(), shop.getName(), shop.getCategory(), shop.getShopType(),
				shop.getStatus(), shop.isOpen(), shop.getAddress().getCity(), shop.getContactNumber(),
				ReferenceResponse.from(shop.getOwner()), shop.getCreatedAt());
	}

}
