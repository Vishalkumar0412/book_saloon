package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

/** All images of the shop, in the order to show them. */
@Getter
@Setter
public class ShopImageOrderRequest {

	@NotEmpty
	private List<@NotNull UUID> imageIds;

}
