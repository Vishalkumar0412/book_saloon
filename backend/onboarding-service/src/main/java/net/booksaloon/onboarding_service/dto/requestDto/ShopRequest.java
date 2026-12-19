package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopType;

import java.util.UUID;

@Getter
@Setter
public class ShopRequest {

	@NotBlank
	@Size(max = 150)
	private String name;

	@Size(max = 2000)
	private String description;

	@Email
	@Size(max = 255)
	private String email;

	@NotNull
	@Pattern(regexp = "[0-9+][0-9 -]{5,19}", message = "must be a valid phone number")
	private String contactNumber;

	@NotNull
	private ShopCategory category;

	@NotNull
	private ShopType shopType;

	/** Admins must choose an owner. A shop owner's own shops are always theirs, so this is ignored. */
	private UUID ownerId;

	/** Set only when this shop is a branch. */
	private UUID parentShopId;

	@Valid
	@NotNull
	private AddressRequest address;

}
