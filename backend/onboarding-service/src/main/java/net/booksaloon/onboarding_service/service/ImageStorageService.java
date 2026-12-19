package net.booksaloon.onboarding_service.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.booksaloon.onboarding_service.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Saves uploaded images in Cloudinary. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageStorageService {

	private final Cloudinary cloudinary;

	/** Returns the https link of the saved image. */
	public String upload(MultipartFile file, String folder) {
		byte[] content = read(file);
		if (!isImage(content)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a JPG, PNG or WebP image");
		}
		try {
			Map<?, ?> saved = cloudinary.uploader().upload(content, Map.of(
					"folder", folder,
					"resource_type", "image",
					// Shrinks big photos. This also drops hidden details such as where the photo was taken.
					"transformation", new Transformation<>().width(2000).height(2000).crop("limit")));
			return (String) saved.get("secure_url");
		}
		// The library reports every refusal, such as a wrong key, as a plain RuntimeException.
		catch (IOException | RuntimeException ex) {
			log.error("Cloudinary did not save an image", ex);
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Could not save the image. Please try again later");
		}
	}

	private static byte[] read(MultipartFile file) {
		try {
			return file.getBytes();
		}
		catch (IOException ex) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the file. Please upload it again");
		}
	}

	/** Looks at the first bytes, because the file name and type sent by the client can be anything. */
	private static boolean isImage(byte[] content) {
		String start = new String(content, 0, Math.min(content.length, 12), StandardCharsets.ISO_8859_1);
		return start.startsWith("\u00FF\u00D8\u00FF") || start.startsWith("\u0089PNG\r\n")
				|| start.startsWith("RIFF") && start.endsWith("WEBP");
	}

}
