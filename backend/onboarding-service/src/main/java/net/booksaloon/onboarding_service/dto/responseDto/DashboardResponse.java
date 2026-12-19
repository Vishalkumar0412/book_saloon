package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.ShopStatus;

import java.util.Map;

/** Counts for the admin home page. Deleted records are not counted. */
@Getter
@AllArgsConstructor
public class DashboardResponse {

	private final Map<ShopStatus, Long> shopsByStatus;

	private final Map<RoleName, Long> usersByRole;

	private final long suspendedUsers;

}
