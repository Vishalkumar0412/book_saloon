package net.booksaloon.onboarding_service.security;

import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.repository.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Loads the user behind a token on every request, so suspending or deleting a user, or changing
 * their roles, takes effect at once. The authentication name is the user's id.
 */
@Component
@RequiredArgsConstructor
public class UserJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	private final UserRepository userRepository;

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		User user = userRepository.findWithRolesById(UUID.fromString(jwt.getSubject()))
				.filter(found -> found.getStatus() == UserStatus.ACTIVE)
				.orElseThrow(() -> new DisabledException("User is not active"));
		return new JwtAuthenticationToken(jwt,
				user.getRoles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList(),
				user.getId().toString());
	}

}
