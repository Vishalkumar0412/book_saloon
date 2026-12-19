package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.time.Instant;

/** The body of every API response, for both success and failure. */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ApiResponse<T> {

	// Boolean, not boolean: Lombok then generates getIsSuccess(), which keeps the JSON name "isSuccess".
	private final Boolean isSuccess;

	private final String message;

	private final T data;

	private final Instant timestamp;

	/** HTTP status code. */
	private final int status;

	public static <T> ApiResponse<T> success(HttpStatus status, String message, T data) {
		return new ApiResponse<>(true, message, data, Instant.now(), status.value());
	}

	public static <T> ApiResponse<T> success(String message, T data) {
		return success(HttpStatus.OK, message, data);
	}

	public static <T> ApiResponse<T> failure(HttpStatusCode status, String message, T data) {
		return new ApiResponse<>(false, message, data, Instant.now(), status.value());
	}

	public static ApiResponse<Void> failure(HttpStatusCode status, String message) {
		return failure(status, message, null);
	}

}
