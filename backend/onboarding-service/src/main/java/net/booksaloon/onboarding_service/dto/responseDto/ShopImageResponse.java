package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.ShopImage;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class ShopImageResponse {

	private final UUID id;

	private final String imageUrl;

	private final int displayOrder;

	public static ShopImageResponse from(ShopImage image) {
		return new ShopImageResponse(image.getId(), image.getImageUrl(), image.getDisplayOrder());
	}

}
