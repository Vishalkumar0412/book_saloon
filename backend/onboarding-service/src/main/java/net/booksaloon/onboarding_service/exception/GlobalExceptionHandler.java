package net.booksaloon.onboarding_service.exception;

import lombok.extern.slf4j.Slf4j;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns every exception into an {@link ApiResponse}. The parent class already maps Spring's own
 * exceptions (bad JSON, wrong method, missing parameter...) to the right status.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ApiResponse<Void>> handleApiException(ApiException ex) {
		return failure(ex.getStatus(), ex.getMessage());
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex) {
		return failure(HttpStatus.UNAUTHORIZED, "Please log in to continue");
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
		return failure(HttpStatus.FORBIDDEN, "You do not have permission to do this");
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
		log.warn("Database constraint violated", ex);
		return failure(HttpStatus.CONFLICT, "This conflicts with existing data");
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
		// The real cause goes to the log only, never to the client.
		log.error("Unexpected error", ex);
		return failure(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again later");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		addErrors(errors, "request", ex.getAllErrors());
		return validationFailure(ex, errors, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (status.is5xxServerError()) {
			// An invalid return value is our bug, not the client's.
			log.error("Invalid controller return value", ex);
			return super.handleHandlerMethodValidationException(ex, headers, status, request);
		}
		Map<String, String> errors = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(result -> addErrors(errors,
				result.getMethodParameter().getParameterName(), result.getResolvableErrors()));
		return validationFailure(ex, errors, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		return handleExceptionInternal(ex, ApiResponse.failure(status, "URL not found"), headers, status, request);
	}

	/** All exceptions handled by the parent class end up here. */
	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
			WebRequest request) {
		if (body instanceof ApiResponse<?>) {
			return new ResponseEntity<>(body, headers, status);
		}
		String message = body instanceof ProblemDetail problem && problem.getDetail() != null ? problem.getDetail()
				: "Request failed";
		return new ResponseEntity<>(ApiResponse.failure(status, message), headers, status);
	}

	private ResponseEntity<Object> validationFailure(Exception ex, Map<String, String> errors, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		return handleExceptionInternal(ex, ApiResponse.failure(status, "Validation failed", errors), headers, status,
				request);
	}

	/** Keeps the first message per field; errors not tied to a field go under {@code fallbackName}. */
	private static void addErrors(Map<String, String> errors, String fallbackName,
			List<? extends MessageSourceResolvable> found) {
		for (MessageSourceResolvable error : found) {
			String name = error instanceof FieldError fieldError ? fieldError.getField() : fallbackName;
			errors.putIfAbsent(name, error.getDefaultMessage());
		}
	}

	private static ResponseEntity<ApiResponse<Void>> failure(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(ApiResponse.failure(status, message));
	}

}
