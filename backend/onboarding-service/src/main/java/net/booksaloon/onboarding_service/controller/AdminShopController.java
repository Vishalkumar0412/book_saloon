package net.booksaloon.onboarding_service.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.dto.requestDto.ShopImageOrderRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopOpenRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopServiceRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopStatusRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopTimingsRequest;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import net.booksaloon.onboarding_service.dto.responseDto.PageResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopDetailResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopSummaryResponse;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.service.AdminShopService;
import net.booksaloon.onboarding_service.util.PageUtil;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AdminShopController {

	private final AdminShopService adminShopService;

	@GetMapping(ApiUrls.ADMIN_SHOPS)
	public ApiResponse<PageResponse<ShopSummaryResponse>> list(@RequestParam(required = false) String search,
			@RequestParam(required = false) ShopStatus status, @RequestParam(required = false) ShopCategory category,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ApiResponse.success("Shops",
				adminShopService.list(search, status, category, PageUtil.newestFirst(page, size)));
	}

	@GetMapping(ApiUrls.ADMIN_SHOP)
	public ApiResponse<ShopDetailResponse> get(@PathVariable UUID id) {
		return ApiResponse.success("Shop", adminShopService.get(id));
	}

	@PostMapping(ApiUrls.ADMIN_SHOPS)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ShopDetailResponse> create(@Valid @RequestBody ShopRequest request) {
		return ApiResponse.success(HttpStatus.CREATED, "Shop created", adminShopService.create(request));
	}

	@PutMapping(ApiUrls.ADMIN_SHOP)
	public ApiResponse<ShopDetailResponse> update(@PathVariable UUID id, @Valid @RequestBody ShopRequest request) {
		return ApiResponse.success("Shop updated", adminShopService.update(id, request));
	}

	@PatchMapping(ApiUrls.ADMIN_SHOP_STATUS)
	public ApiResponse<Void> changeStatus(@PathVariable UUID id, @Valid @RequestBody ShopStatusRequest request) {
		adminShopService.changeStatus(id, request.getStatus());
		return ApiResponse.success("Status changed", null);
	}

	@PatchMapping(ApiUrls.ADMIN_SHOP_OPEN)
	public ApiResponse<Void> changeOpen(@PathVariable UUID id, @Valid @RequestBody ShopOpenRequest request) {
		adminShopService.changeOpen(id, request.getIsOpen());
		return ApiResponse.success(request.getIsOpen() ? "Shop opened" : "Shop closed", null);
	}

	@DeleteMapping(ApiUrls.ADMIN_SHOP)
	public ApiResponse<Void> delete(@PathVariable UUID id) {
		adminShopService.delete(id);
		return ApiResponse.success("Shop deleted", null);
	}

	@PutMapping(ApiUrls.ADMIN_SHOP_TIMINGS)
	public ApiResponse<Void> updateTimings(@PathVariable UUID id, @Valid @RequestBody ShopTimingsRequest request) {
		adminShopService.updateTimings(id, request.getTimings());
		return ApiResponse.success("Timings saved", null);
	}

	@PostMapping(ApiUrls.ADMIN_SHOP_SERVICES)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<Void> addService(@PathVariable UUID id, @Valid @RequestBody ShopServiceRequest request) {
		adminShopService.addService(id, request);
		return ApiResponse.success(HttpStatus.CREATED, "Service added", null);
	}

	@PutMapping(ApiUrls.ADMIN_SHOP_SERVICE)
	public ApiResponse<Void> updateService(@PathVariable UUID id, @PathVariable UUID serviceId,
			@Valid @RequestBody ShopServiceRequest request) {
		adminShopService.updateService(id, serviceId, request);
		return ApiResponse.success("Service updated", null);
	}

	@DeleteMapping(ApiUrls.ADMIN_SHOP_SERVICE)
	public ApiResponse<Void> deleteService(@PathVariable UUID id, @PathVariable UUID serviceId) {
		adminShopService.deleteService(id, serviceId);
		return ApiResponse.success("Service deleted", null);
	}

	/** Admins can reorder and delete images, but not add new ones. */
	@PutMapping(ApiUrls.ADMIN_SHOP_IMAGES)
	public ApiResponse<Void> reorderImages(@PathVariable UUID id, @Valid @RequestBody ShopImageOrderRequest request) {
		adminShopService.reorderImages(id, request.getImageIds());
		return ApiResponse.success("Image order saved", null);
	}

	@DeleteMapping(ApiUrls.ADMIN_SHOP_IMAGE)
	public ApiResponse<Void> deleteImage(@PathVariable UUID id, @PathVariable UUID imageId) {
		adminShopService.deleteImage(id, imageId);
		return ApiResponse.success("Image deleted", null);
	}

}
