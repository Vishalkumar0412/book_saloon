package net.booksaloon.onboarding_service.config;

import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudinaryConfigTests {

	private final CloudinaryConfig config = new CloudinaryConfig();

	@Test
	void readsTheUrl() {
		Cloudinary cloudinary = config.cloudinary("cloudinary://test-key:test-secret@test-cloud");

		assertThat(cloudinary.config.cloudName).isEqualTo("test-cloud");
		assertThat(cloudinary.config.apiKey).isEqualTo("test-key");
		assertThat(cloudinary.config.apiSecret).isEqualTo("test-secret");
		assertThat(cloudinary.url().generate("shops/photo.jpg"))
				.startsWith("https://res.cloudinary.com/test-cloud/image/upload/");
		// Loads the HTTP client, which would fail here if a library it needs were missing
		assertThat(cloudinary.uploader()).isNotNull();
	}

	@Test
	void wrongUrlDoesNotLeakTheSecret() {
		assertThatThrownBy(() -> config.cloudinary("CLOUDINARY_URL=cloudinary://key:test-secret@cloud"))
				.hasMessageStartingWith("CLOUDINARY_URL must look like").hasNoCause();
	}

	@Test
	void startsWithoutAUrl() {
		assertThat(config.cloudinary("").config.cloudName).isNull();
	}

}
