package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.entity.ShopImage;
import net.booksaloon.onboarding_service.entity.ShopServiceEntity;
import net.booksaloon.onboarding_service.entity.ShopTiming;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.ShopType;
import net.booksaloon.onboarding_service.enums.UserStatus;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** A shop with everything that belongs to it, leaving out deleted parts. */
@Getter
@AllArgsConstructor
public class ShopDetailResponse {

	private final UUID id;

	private final String name;

	private final String description;

	private final String email;

	private final String contactNumber;

	private final ShopCategory category;

	private final ShopType shopType;

	private final ShopStatus status;

	private final Boolean isOpen;

	private final Instant createdAt;

	private final ReferenceResponse owner;

	/** Null unless this shop is a branch. */
	private final ReferenceResponse parentShop;

	private final AddressResponse address;

	private final List<ShopTimingResponse> timings;

	private final List<ShopServiceResponse> services;

	private final List<ShopImageResponse> images;

	private final List<ReferenceResponse> staff;

	private final List<ReferenceResponse> branches;

	public static ShopDetailResponse from(Shop shop) {
		return new ShopDetailResponse(shop.getId(), shop.getName(), shop.getDescription(), shop.getEmail(),
				shop.getContactNumber(), shop.getCategory(), shop.getShopType(), shop.getStatus(), shop.isOpen(),
				shop.getCreatedAt(), ReferenceResponse.from(shop.getOwner()),
				ReferenceResponse.from(shop.getParentShop()), AddressResponse.from(shop.getAddress()),
				shop.getTimings().stream().sorted(Comparator.comparing(ShopTiming::getDayOfWeek))
						.map(ShopTimingResponse::from).toList(),
				shop.getServices().stream().filter(service -> service.getStatus() != RecordStatus.DELETED)
						.sorted(Comparator.comparing(ShopServiceEntity::getName))
						.map(ShopServiceResponse::from).toList(),
				shop.getImages().stream().filter(image -> image.getStatus() != RecordStatus.DELETED)
						.sorted(Comparator.comparing(ShopImage::getDisplayOrder))
						.map(ShopImageResponse::from).toList(),
				shop.getStaff().stream().filter(user -> user.getStatus() != UserStatus.DELETED)
						.map(ReferenceResponse::from).toList(),
				shop.getBranches().stream().filter(branch -> branch.getStatus() != ShopStatus.DELETED)
						.map(ReferenceResponse::from).toList());
	}

}
