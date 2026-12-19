package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Setter
public class ShopTimingRequest {

	@NotNull
	private DayOfWeek dayOfWeek;

	@NotNull
	private Boolean isClosed;

	/** Both times are required unless the shop is closed on this day. */
	private LocalTime opensAt;

	private LocalTime closesAt;

}
