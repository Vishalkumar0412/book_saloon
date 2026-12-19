package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

/** A staff member as shown to the shop owner. */
@Getter
@AllArgsConstructor
public class StaffResponse {

	private final UUID id;

	private final String fullName;

	private final String email;

	private final String mobileNumber;

	private final UserStatus status;

	private final Instant createdAt;

	/**
	 * Hides the email and number of someone who also uses the app in another role. Otherwise an owner
	 * could look up anyone's email by adding their number as staff, or the other way round.
	 */
	public static StaffResponse from(User user) {
		boolean onlyStaff = user.getRoles().size() == 1;
		return new StaffResponse(user.getId(), user.getFullName(), onlyStaff ? user.getEmail() : null,
				onlyStaff ? user.getMobileNumber() : null, user.getStatus(), user.getCreatedAt());
	}

}
