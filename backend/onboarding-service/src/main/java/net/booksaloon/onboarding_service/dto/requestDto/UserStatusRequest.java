package net.booksaloon.onboarding_service.dto.requestDto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.UserStatus;

@Getter
@Setter
public class UserStatusRequest {

	@NotNull
	private UserStatus status;

}
