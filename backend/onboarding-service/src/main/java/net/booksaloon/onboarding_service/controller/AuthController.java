package net.booksaloon.onboarding_service.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.dto.requestDto.AdminLoginRequest;
import net.booksaloon.onboarding_service.dto.requestDto.GoogleLoginRequest;
import net.booksaloon.onboarding_service.dto.requestDto.RefreshTokenRequest;
import net.booksaloon.onboarding_service.dto.requestDto.SendOtpRequest;
import net.booksaloon.onboarding_service.dto.requestDto.VerifyOtpRequest;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import net.booksaloon.onboarding_service.dto.responseDto.LoginResponse;
import net.booksaloon.onboarding_service.service.AuthService;
import net.booksaloon.onboarding_service.service.OtpService;
import net.booksaloon.onboarding_service.service.TokenService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final OtpService otpService;
	private final TokenService tokenService;

	@PostMapping(ApiUrls.GOOGLE_LOGIN)
	public ApiResponse<LoginResponse> loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
		return ApiResponse.success("Logged in", authService.loginWithGoogle(request.getIdToken(), request.getRole()));
	}

	@PostMapping(ApiUrls.ADMIN_LOGIN)
	public ApiResponse<LoginResponse> loginAdmin(@Valid @RequestBody AdminLoginRequest request) {
		return ApiResponse.success("Logged in", authService.loginAdmin(request.getEmail(), request.getPassword()));
	}

	@PostMapping(ApiUrls.SEND_OTP)
	public ApiResponse<Void> sendOtp(@Valid @RequestBody SendOtpRequest request) {
		otpService.send(request.getMobileNumber());
		return ApiResponse.success("OTP sent", null);
	}

	@PostMapping(ApiUrls.VERIFY_OTP)
	public ApiResponse<LoginResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
		return ApiResponse.success("Logged in",
				authService.loginWithOtp(request.getMobileNumber(), request.getOtp(), request.getRole()));
	}

	@PostMapping(ApiUrls.REFRESH_TOKEN)
	public ApiResponse<LoginResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
		return ApiResponse.success("Token refreshed", tokenService.refresh(request.getRefreshToken()));
	}

}
