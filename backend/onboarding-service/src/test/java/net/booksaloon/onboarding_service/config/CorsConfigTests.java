package net.booksaloon.onboarding_service.config;

import net.booksaloon.onboarding_service.constant.ApiUrls;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.cors.allowed-origins=https://app.example.com,https://admin.example.com")
@AutoConfigureMockMvc
class CorsConfigTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void allowsOnlyTheConfiguredFrontends() throws Exception {
		preflight("https://app.example.com").andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "https://app.example.com"));
		preflight("https://admin.example.com").andExpect(status().isOk());
		preflight("https://evil.example.com").andExpect(status().isForbidden())
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

	private ResultActions preflight(String origin) throws Exception {
		return mvc.perform(options(ApiUrls.API_V1 + "/shops")
				.header("Origin", origin)
				.header("Access-Control-Request-Method", "PUT")
				.header("Access-Control-Request-Headers", "authorization,content-type"));
	}

}
