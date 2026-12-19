package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.RecordStatus;

import java.math.BigDecimal;

@Getter
@Setter
public class ShopServiceRequest {

	@NotBlank
	@Size(max = 150)
	private String name;

	@Size(max = 2000)
	private String description;

	@NotNull
	@DecimalMin("0")
	@Digits(integer = 8, fraction = 2)
	private BigDecimal price;

	@NotNull
	@Min(1)
	@Max(1440)
	private Integer durationMinutes;

	@NotNull
	private RecordStatus status;

}
