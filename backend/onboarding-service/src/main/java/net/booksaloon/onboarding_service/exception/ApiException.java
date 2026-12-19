package net.booksaloon.onboarding_service.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Throw this for expected failures. The message is shown to the client, so keep it safe to expose. */
@Getter
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	public ApiException(HttpStatus status, String message) {
		super(message);
		this.status = status;
	}

}
