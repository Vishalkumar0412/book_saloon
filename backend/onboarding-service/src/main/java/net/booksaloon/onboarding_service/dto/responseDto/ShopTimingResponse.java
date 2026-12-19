package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.ShopTiming;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@AllArgsConstructor
public class ShopTimingResponse {

	private final DayOfWeek dayOfWeek;

	private final Boolean isClosed;

	private final LocalTime opensAt;

	private final LocalTime closesAt;

	public static ShopTimingResponse from(ShopTiming timing) {
		return new ShopTimingResponse(timing.getDayOfWeek(), timing.isClosed(), timing.getOpensAt(),
				timing.getClosesAt());
	}

}
