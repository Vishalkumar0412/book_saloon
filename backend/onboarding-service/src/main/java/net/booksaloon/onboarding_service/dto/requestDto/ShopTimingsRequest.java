package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ShopTimingsRequest {

	@NotEmpty
	private List<@Valid @NotNull ShopTimingRequest> timings;

}
