package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.UserStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** A user as shown to admins. */
@Getter
@AllArgsConstructor
public class AdminUserResponse {

	private final UUID id;

	private final String fullName;

	private final String email;

	private final Boolean isEmailVerified;

	private final String mobileNumber;

	private final Boolean isMobileVerified;

	private final Set<RoleName> roles;

	private final UserStatus status;

	/** The shop a staff member works at. */
	private final ReferenceResponse shop;

	private final Instant createdAt;

	public static AdminUserResponse from(User user) {
		return new AdminUserResponse(user.getId(), user.getFullName(), user.getEmail(), user.isEmailVerified(),
				user.getMobileNumber(), user.isMobileVerified(), user.getRoles(), user.getStatus(),
				ReferenceResponse.from(user.getShop()), user.getCreatedAt());
	}

}
