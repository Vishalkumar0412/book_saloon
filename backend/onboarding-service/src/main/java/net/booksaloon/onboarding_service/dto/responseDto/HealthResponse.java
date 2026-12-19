package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

@Getter
@AllArgsConstructor
public class HealthResponse {

	private final String status;

	/** Each checked part, e.g. "db", with its status. */
	private final Map<String, String> components;

}
