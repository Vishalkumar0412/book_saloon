package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.ShopStatus;

@Getter
@Setter
public class ShopStatusRequest {

	@NotNull
	private ShopStatus status;

}
