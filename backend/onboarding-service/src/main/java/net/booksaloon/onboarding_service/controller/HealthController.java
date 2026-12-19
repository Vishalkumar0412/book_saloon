package net.booksaloon.onboarding_service.controller;

import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import net.booksaloon.onboarding_service.dto.responseDto.HealthResponse;
import org.springframework.boot.health.actuate.endpoint.CompositeHealthDescriptor;
import org.springframework.boot.health.actuate.endpoint.HealthDescriptor;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.contributor.Status;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.TreeMap;

@RestController
@RequiredArgsConstructor
public class HealthController {

	private final HealthEndpoint healthEndpoint;

	/** Public, so it returns only statuses and no details such as error messages or disk paths. */
	@GetMapping(ApiUrls.HEALTH)
	public ResponseEntity<ApiResponse<HealthResponse>> health() {
		HealthDescriptor health = healthEndpoint.health();

		Map<String, String> components = new TreeMap<>();
		if (health instanceof CompositeHealthDescriptor composite) {
			composite.getComponents().forEach((name, part) -> components.put(name, part.getStatus().getCode()));
		}
		HealthResponse data = new HealthResponse(health.getStatus().getCode(), components);

		if (Status.UP.equals(health.getStatus())) {
			return ResponseEntity.ok(ApiResponse.success("App is healthy", data));
		}
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(ApiResponse.failure(HttpStatus.SERVICE_UNAVAILABLE, "App is unhealthy", data));
	}

}
