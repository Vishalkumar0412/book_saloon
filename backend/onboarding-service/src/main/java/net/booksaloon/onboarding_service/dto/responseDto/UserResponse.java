package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.RoleName;

import java.util.Set;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class UserResponse {

	private final UUID id;

	private final String fullName;

	private final String email;

	private final String mobileNumber;

	private final Set<RoleName> roles;

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getMobileNumber(),
				user.getRoles());
	}

}
