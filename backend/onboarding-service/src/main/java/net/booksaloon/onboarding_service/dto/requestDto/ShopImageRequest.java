package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShopImageRequest {

	@NotNull
	@Size(max = 1000)
	@Pattern(regexp = "https?://\\S+", message = "must be a link starting with http:// or https://")
	private String imageUrl;

	@NotNull
	@Min(0)
	private Integer displayOrder;

}
