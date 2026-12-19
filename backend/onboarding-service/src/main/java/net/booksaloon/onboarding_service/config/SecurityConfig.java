package net.booksaloon.onboarding_service.config;

import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.security.UserJwtConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, UserJwtConverter userJwtConverter,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
		// Security errors happen before controllers, so pass them to GlobalExceptionHandler.
		AuthenticationEntryPoint notLoggedIn = (request, response, ex) ->
				exceptionResolver.resolveException(request, response, null, ex);

		return http
				// Safe only while the API is stateless: no session cookie means nothing for CSRF to abuse.
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(ApiUrls.publicUrls()).permitAll()
						.requestMatchers(ApiUrls.ADMIN_ALL).hasRole(RoleName.ADMIN.name())
						.requestMatchers(ApiUrls.OWNER_ALL).hasRole(RoleName.SHOP_OWNER.name())
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.jwtAuthenticationConverter(userJwtConverter))
						.authenticationEntryPoint(notLoggedIn))
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint(notLoggedIn)
						.accessDeniedHandler((request, response, ex) ->
								exceptionResolver.resolveException(request, response, null, ex)))
				.build();
	}

}
