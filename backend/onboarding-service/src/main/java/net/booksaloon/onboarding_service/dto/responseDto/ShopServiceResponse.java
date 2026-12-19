package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.ShopServiceEntity;
import net.booksaloon.onboarding_service.enums.RecordStatus;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class ShopServiceResponse {

	private final UUID id;

	private final String name;

	private final String description;

	private final BigDecimal price;

	private final int durationMinutes;

	private final RecordStatus status;

	public static ShopServiceResponse from(ShopServiceEntity service) {
		return new ShopServiceResponse(service.getId(), service.getName(), service.getDescription(),
				service.getPrice(), service.getDurationMinutes(), service.getStatus());
	}

}
