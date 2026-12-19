package net.booksaloon.onboarding_service.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(GlobalExceptionHandlerTests.FailingController.class)
@WithMockUser
class GlobalExceptionHandlerTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void successUsesTheSameFormat() throws Exception {
		mvc.perform(get("/test/ok"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(5))
				.andExpect(jsonPath("$.isSuccess").value(true))
				.andExpect(jsonPath("$.message").value("Done"))
				.andExpect(jsonPath("$.data").value("hello"))
				.andExpect(jsonPath("$.timestamp").isString())
				.andExpect(jsonPath("$.status").value(200));
	}

	@Test
	@WithAnonymousUser
	void notLoggedIn() throws Exception {
		expectFailure(get("/test/ok"), 401, "Please log in to continue");
	}

	@Test
	void expectedFailures() throws Exception {
		expectFailure(get("/test/fail/api"), 404, "Shop not found");
		expectFailure(get("/test/fail/denied"), 403, "You do not have permission to do this");
		expectFailure(get("/test/fail/conflict"), 409, "This conflicts with existing data");
	}

	@Test
	void unexpectedErrorHidesTheCause() throws Exception {
		expectFailure(get("/test/fail/other"), 500, "Something went wrong. Please try again later");
	}

	@Test
	void requestErrorsFromSpring() throws Exception {
		expectFailure(get("/no-such-url"), 404, "URL not found");
		expectFailure(post("/test/ok"), 405, "Method 'POST' is not supported.");
		expectFailure(post("/test/body").contentType(MediaType.APPLICATION_JSON).content("{bad"), 400,
				"Failed to read request");
	}

	@Test
	void validationErrorsAreListedByField() throws Exception {
		expectFailure(post("/test/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"), 400,
				"Validation failed").andExpect(jsonPath("$.data.name").value("must not be blank"));
		expectFailure(get("/test/param").param("page", "0"), 400, "Validation failed")
				.andExpect(jsonPath("$.data.page").value("must be greater than or equal to 1"));
	}

	private ResultActions expectFailure(RequestBuilder request, int status, String message) throws Exception {
		return mvc.perform(request)
				.andExpect(status().is(status))
				.andExpect(jsonPath("$.isSuccess").value(false))
				.andExpect(jsonPath("$.message").value(message))
				.andExpect(jsonPath("$.status").value(status));
	}

	record Body(@NotBlank String name) {
	}

	@RestController
	static class FailingController {

		@GetMapping("/test/ok")
		ApiResponse<String> ok() {
			return ApiResponse.success("Done", "hello");
		}

		@GetMapping("/test/fail/{type}")
		void fail(@PathVariable String type) {
			throw switch (type) {
				case "api" -> new ApiException(HttpStatus.NOT_FOUND, "Shop not found");
				case "denied" -> new AccessDeniedException("secret detail");
				case "conflict" -> new DataIntegrityViolationException("secret detail");
				default -> new IllegalStateException("secret detail");
			};
		}

		@PostMapping("/test/body")
		void body(@Valid @RequestBody Body body) {
		}

		@GetMapping("/test/param")
		void param(@RequestParam @Min(1) int page) {
		}

	}

}
