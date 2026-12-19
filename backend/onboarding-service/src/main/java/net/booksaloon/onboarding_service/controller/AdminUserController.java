package net.booksaloon.onboarding_service.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.dto.requestDto.UserRequest;
import net.booksaloon.onboarding_service.dto.requestDto.UserStatusRequest;
import net.booksaloon.onboarding_service.dto.responseDto.AdminUserResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import net.booksaloon.onboarding_service.dto.responseDto.PageResponse;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.service.AdminUserService;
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
public class AdminUserController {

	private final AdminUserService adminUserService;

	@GetMapping(ApiUrls.ADMIN_USERS)
	public ApiResponse<PageResponse<AdminUserResponse>> list(@RequestParam(required = false) String search,
			@RequestParam(required = false) RoleName role, @RequestParam(required = false) UserStatus status,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ApiResponse.success("Users",
				adminUserService.list(search, role, status, PageUtil.newestFirst(page, size)));
	}

	@PostMapping(ApiUrls.ADMIN_USERS)
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<AdminUserResponse> create(@Valid @RequestBody UserRequest request) {
		return ApiResponse.success(HttpStatus.CREATED, "User created", adminUserService.create(request));
	}

	@PutMapping(ApiUrls.ADMIN_USER)
	public ApiResponse<AdminUserResponse> update(@PathVariable UUID id, @Valid @RequestBody UserRequest request) {
		return ApiResponse.success("User updated", adminUserService.update(id, request));
	}

	@PatchMapping(ApiUrls.ADMIN_USER_STATUS)
	public ApiResponse<Void> changeStatus(@PathVariable UUID id, @Valid @RequestBody UserStatusRequest request) {
		adminUserService.changeStatus(id, request.getStatus());
		return ApiResponse.success("Status changed", null);
	}

	@DeleteMapping(ApiUrls.ADMIN_USER)
	public ApiResponse<Void> delete(@PathVariable UUID id) {
		adminUserService.delete(id);
		return ApiResponse.success("User deleted", null);
	}

}
