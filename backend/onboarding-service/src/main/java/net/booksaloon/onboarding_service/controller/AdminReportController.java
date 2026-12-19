package net.booksaloon.onboarding_service.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.dto.responseDto.ApiResponse;
import net.booksaloon.onboarding_service.dto.responseDto.AuditLogResponse;
import net.booksaloon.onboarding_service.dto.responseDto.DashboardResponse;
import net.booksaloon.onboarding_service.dto.responseDto.MigrationResponse;
import net.booksaloon.onboarding_service.dto.responseDto.PageResponse;
import net.booksaloon.onboarding_service.enums.AuditAction;
import net.booksaloon.onboarding_service.service.AdminReportService;
import net.booksaloon.onboarding_service.util.PageUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AdminReportController {

	private final AdminReportService adminReportService;

	@GetMapping(ApiUrls.ADMIN_DASHBOARD)
	public ApiResponse<DashboardResponse> dashboard() {
		return ApiResponse.success("Dashboard", adminReportService.dashboard());
	}

	@GetMapping(ApiUrls.ADMIN_AUDIT_LOGS)
	public ApiResponse<PageResponse<AuditLogResponse>> auditLogs(@RequestParam(required = false) String entityType,
			@RequestParam(required = false) UUID entityId, @RequestParam(required = false) AuditAction action,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return ApiResponse.success("Audit logs",
				adminReportService.auditLogs(entityType, entityId, action, PageUtil.newestFirst(page, size)));
	}

	@GetMapping(ApiUrls.ADMIN_MIGRATIONS)
	public ApiResponse<List<MigrationResponse>> migrations() {
		return ApiResponse.success("Database migrations", adminReportService.migrations());
	}

}
