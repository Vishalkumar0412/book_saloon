package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShopOpenRequest {

	@NotNull
	private Boolean isOpen;

}
