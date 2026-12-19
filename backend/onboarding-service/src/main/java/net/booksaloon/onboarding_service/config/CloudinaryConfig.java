package net.booksaloon.onboarding_service.config;

import com.cloudinary.Cloudinary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/** Client for Cloudinary, which stores the app's images and other assets. */
@Slf4j
@Configuration
public class CloudinaryConfig {

	@Bean
	Cloudinary cloudinary(@Value("${app.cloudinary.url}") String url) {
		if (url.isBlank()) {
			log.warn("CLOUDINARY_URL is empty, so assets cannot be uploaded");
		}
		Cloudinary cloudinary = url.isBlank() ? new Cloudinary(Map.of()) : connect(url);
		// Give out https links only
		cloudinary.config.secure = true;
		// Seconds to wait for an answer. Without this it could wait forever
		cloudinary.config.timeout = 30;
		return cloudinary;
	}

	private static Cloudinary connect(String url) {
		try {
			return new Cloudinary(url);
		}
		catch (IllegalArgumentException ex) {
			// The original error is left out because it prints the API secret
			throw new IllegalStateException(
					"CLOUDINARY_URL must look like cloudinary://<api key>:<api secret>@<cloud name>");
		}
	}

}
