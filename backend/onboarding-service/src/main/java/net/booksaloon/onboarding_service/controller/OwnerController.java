package net.booksaloon.onboarding_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.dto.requestDto.ShopImageOrderRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopRequest;
import net.booksaloon.onboarding_service.dto.requestDto.StaffRequest;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopDetailResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopImageResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopSummaryResponse;
import net.booksaloon.onboarding_service.dto.responseDto.StaffResponse;
import net.booksaloon.onboarding_service.service.OwnerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/** For the logged-in shop owner: their own shops, with the images and staff of each shop. */
@RestController
@RequiredArgsConstructor
public class OwnerController {

	private final OwnerService ownerService;

	@GetMapping(ApiUrls.OWNER_SHOPS)
	public ApiResponse<List<ShopSummaryResponse>> shops(Authentication login) {
		return ApiResponse.success("Your shops", ownerService.shops(userId(login)));
	}

	@GetMapping(ApiUrls.OWNER_SHOP)
	public ApiResponse<ShopDetailResponse> shop(Authentication login, @PathVariable UUID id) {
		return ApiResponse.success("Shop", ownerService.shop(userId(login), id));
	}

	@PostMapping(ApiUrls.OWNER_SHOPS)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ShopDetailResponse> createShop(Authentication login, @Valid @RequestBody ShopRequest request) {
		return ApiResponse.success(HttpStatus.CREATED, "Shop created. It is waiting for approval",
				ownerService.createShop(userId(login), request));
	}

	@PutMapping(ApiUrls.OWNER_SHOP)
	public ApiResponse<ShopDetailResponse> updateShop(Authentication login, @PathVariable UUID id,
			@Valid @RequestBody ShopRequest request) {
		return ApiResponse.success("Shop updated", ownerService.updateShop(userId(login), id, request));
	}

	@GetMapping(ApiUrls.OWNER_SHOP_STAFF)
	public ApiResponse<List<StaffResponse>> staff(Authentication login, @PathVariable UUID id) {
		return ApiResponse.success("Staff", ownerService.staff(userId(login), id));
	}

	@PostMapping(ApiUrls.OWNER_SHOP_STAFF)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<StaffResponse> addStaff(Authentication login, @PathVariable UUID id,
			@Valid @RequestBody StaffRequest request) {
		return ApiResponse.success(HttpStatus.CREATED, "Staff member added",
				ownerService.addStaff(userId(login), id, request));
	}

	@PutMapping(ApiUrls.OWNER_SHOP_STAFF_MEMBER)
	public ApiResponse<StaffResponse> updateStaff(Authentication login, @PathVariable UUID id,
			@PathVariable UUID staffId, @Valid @RequestBody StaffRequest request) {
		return ApiResponse.success("Staff member updated",
				ownerService.updateStaff(userId(login), id, staffId, request));
	}

	@DeleteMapping(ApiUrls.OWNER_SHOP_STAFF_MEMBER)
	public ApiResponse<Void> deleteStaff(Authentication login, @PathVariable UUID id, @PathVariable UUID staffId) {
		ownerService.deleteStaff(userId(login), id, staffId);
		return ApiResponse.success("Staff member removed", null);
	}

	@PostMapping(value = ApiUrls.OWNER_SHOP_IMAGES, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ShopImageResponse> addImage(Authentication login, @PathVariable UUID id,
			@RequestPart MultipartFile file) {
		return ApiResponse.success(HttpStatus.CREATED, "Image added", ownerService.addImage(userId(login), id, file));
	}

	@PutMapping(ApiUrls.OWNER_SHOP_IMAGES)
	public ApiResponse<Void> reorderImages(Authentication login, @PathVariable UUID id,
			@Valid @RequestBody ShopImageOrderRequest request) {
		ownerService.reorderImages(userId(login), id, request.getImageIds());
		return ApiResponse.success("Image order saved", null);
	}

	@DeleteMapping(ApiUrls.OWNER_SHOP_IMAGE)
	public ApiResponse<Void> deleteImage(Authentication login, @PathVariable UUID id, @PathVariable UUID imageId) {
		ownerService.deleteImage(userId(login), id, imageId);
		return ApiResponse.success("Image deleted", null);
	}

	/** See UserJwtConverter: the authentication name is the user's id. */
	private static UUID userId(Authentication login) {
		return UUID.fromString(login.getName());
	}

}
