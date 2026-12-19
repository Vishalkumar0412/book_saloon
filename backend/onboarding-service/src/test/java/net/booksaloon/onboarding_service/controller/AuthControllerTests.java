package net.booksaloon.onboarding_service.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.entity.AuditLog;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.AuditAction;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.repository.RoleRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import net.booksaloon.onboarding_service.security.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.otp.dummy-code=1234")
@AutoConfigureMockMvc
@Transactional
class AuthControllerTests {

	private final String googleId = UUID.randomUUID().toString();
	private final String email = UUID.randomUUID() + "@example.com";
	private final String mobile = "+9100" + ThreadLocalRandom.current().nextLong(10_000_000L, 99_999_999L);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private EntityManager em;

	@Autowired
	private UserRepository users;

	@Autowired
	private RoleRepository roles;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private GoogleTokenVerifier googleTokenVerifier;

	@Test
	void firstLoginCreatesCustomerAndLaterLoginsReuseIt() throws Exception {
		String token = login();
		login();

		User user = currentUser();
		assertThat(user.getRoles()).containsExactly(RoleName.CUSTOMER);
		assertThat(user.isEmailVerified()).isTrue();
		assertThat(em.createQuery("from AuditLog where entityId = :id and action = :action", AuditLog.class)
				.setParameter("id", user.getId()).setParameter("action", AuditAction.LOGIN).getResultList())
				.hasSize(2).allMatch(log -> log.getActor().equals(user.getId().toString()));
		expectLoggedIn(token, true);
	}

	@Test
	void staffAddedByEmailKeepTheirAccount() throws Exception {
		User staff = new User();
		staff.setFullName("Staff");
		staff.setEmail(email.toUpperCase());
		staff.addRole(roles.findByName(RoleName.STAFF).orElseThrow());
		users.saveAndFlush(staff);

		login();

		assertThat(currentUser().getId()).isEqualTo(staff.getId());
		assertThat(currentUser().getRoles()).containsExactly(RoleName.STAFF);
	}

	@Test
	void suspendingBlocksLoginAndExistingTokens() throws Exception {
		String token = login();
		currentUser().setStatus(UserStatus.SUSPENDED);
		em.flush();

		expectLoggedIn(token, false);
		requestLogin(true).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Your account is suspended"));
	}

	@Test
	void deletedUserGetsNewAccount() throws Exception {
		String oldToken = login();
		UUID oldId = currentUser().getId();
		currentUser().markDeleted();
		em.flush();

		login();

		assertThat(currentUser().getId()).isNotEqualTo(oldId);
		expectLoggedIn(oldToken, false);
	}

	@Test
	void rejectsUnverifiedEmailAndEmailOfAnotherGoogleAccount() throws Exception {
		requestLogin(false).andExpect(status().isForbidden());

		login();
		currentUser().setGoogleId("someone-else");
		em.flush();
		requestLogin(true).andExpect(status().isConflict());
	}

	@Test
	void rejectsMissingOrForgedTokens() throws Exception {
		mvc.perform(post(ApiUrls.GOOGLE_LOGIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.idToken").exists());
		expectLoggedIn("not-a-token", false);
		String token = login();
		expectLoggedIn(token.substring(0, token.lastIndexOf('.') + 1) + "A".repeat(43), false);
	}

	@Test
	void googleLoginNeverLinksToAnAccountThatUsesAMobileNumber() throws Exception {
		loginWithOtp();
		userByMobile().setEmail(email);
		em.flush();

		requestLogin(true).andExpect(status().isConflict());
	}

	@Test
	void otpLoginCreatesCustomerAndLaterLoginsReuseIt() throws Exception {
		expectLoggedIn(loginWithOtp().get("accessToken"), true);
		UUID id = userByMobile().getId();
		loginWithOtp();

		assertThat(userByMobile().getId()).isEqualTo(id);
		assertThat(userByMobile().getRoles()).containsExactly(RoleName.CUSTOMER);
	}

	@Test
	void otpLoginKeepsStaffAccountButNotOneThatOnlyClaimsTheNumber() throws Exception {
		login();
		currentUser().setMobileNumber(mobile);
		User staff = new User();
		staff.setFullName("Staff");
		staff.setMobileNumber(mobile);
		staff.addRole(roles.findByName(RoleName.STAFF).orElseThrow());
		users.saveAndFlush(staff);

		loginWithOtp();

		assertThat(userByMobile().getId()).isEqualTo(staff.getId());
	}

	@Test
	void otpWorksOnceAndStopsAfterFiveWrongGuesses() throws Exception {
		verifyOtp("1234").andExpect(status().isUnauthorized());
		loginWithOtp();
		verifyOtp("1234").andExpect(status().isUnauthorized());

		postJson(ApiUrls.SEND_OTP, Map.of("mobileNumber", mobile)).andExpect(status().isOk());
		for (int i = 0; i < 5; i++) {
			verifyOtp("0000").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Wrong OTP"));
		}
		verifyOtp("1234").andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Please request a new OTP"));
	}

	@Test
	void rejectsBadMobileNumberAndOtpFormat() throws Exception {
		postJson(ApiUrls.VERIFY_OTP, Map.of("mobileNumber", "9876543210", "otp", "12345"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.mobileNumber").exists())
				.andExpect(jsonPath("$.data.otp").value("must be 4 digits"));
	}

	@Test
	void refreshTokenWorksOnceAndReuseLogsOutEverywhere() throws Exception {
		String first = loginWithOtp().get("refreshToken");
		Map<String, String> second = tokens(refresh(first).andExpect(status().isOk()));
		expectLoggedIn(second.get("accessToken"), true);

		refresh(first).andExpect(status().isUnauthorized());
		em.flush();
		em.clear();
		refresh(second.get("refreshToken")).andExpect(status().isUnauthorized());
	}

	@Test
	void refreshRejectsForgedTokensAndSuspendedUsers() throws Exception {
		String token = loginWithOtp().get("refreshToken");
		String id = token.substring(0, token.indexOf('.') + 1);
		refresh("junk").andExpect(status().isUnauthorized());
		refresh(id + "A".repeat(43)).andExpect(status().isUnauthorized());
		refresh(id + "A".repeat(500)).andExpect(status().isUnauthorized());

		userByMobile().setStatus(UserStatus.SUSPENDED);
		em.flush();
		refresh(token).andExpect(status().isUnauthorized());
	}

	@Test
	void onlyHashesAreStoredAndNoneReachTheAuditLog() throws Exception {
		loginWithOtp();

		assertThat(em.createQuery("select codeHash from OtpCode where mobileNumber = :mobile", String.class)
				.setParameter("mobile", mobile).getResultList()).hasSize(1).allMatch(hash -> hash.startsWith("$2"));
		assertThat(em.createQuery("select tokenHash from RefreshToken where user = :user", String.class)
				.setParameter("user", userByMobile()).getResultList())
				.hasSize(1).allMatch(hash -> hash.startsWith("$2"));
		assertThat(em.createQuery("select count(*) from AuditLog where entityType in ('OtpCode', 'RefreshToken')",
				Long.class).getSingleResult()).isZero();
	}

	@Test
	void onlyAdminsCanUsePasswordLogin() throws Exception {
		User admin = userWithPassword(RoleName.ADMIN, email);
		userWithPassword(RoleName.CUSTOMER, "customer-" + email);

		Map<String, String> tokens = tokens(adminLogin(email, "Secret@1").andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.roles[0]").value("ADMIN")));
		expectLoggedIn(tokens.get("accessToken"), true);

		adminLogin(email, "wrong").andExpect(status().isUnauthorized());
		adminLogin("nobody-" + email, "Secret@1").andExpect(status().isUnauthorized());
		adminLogin("customer-" + email, "Secret@1").andExpect(status().isUnauthorized());
		assertThat(em.createQuery("from AuditLog where entityId = :id and action = :action and entityType = 'User'",
				AuditLog.class)
				.setParameter("id", admin.getId()).setParameter("action", AuditAction.CREATED).getSingleResult()
				.getChanges()).doesNotContainKey("passwordHash");
	}

	@Test
	void adminAccountCannotBeTakenOverWithGoogleOrOtp() throws Exception {
		User admin = userWithPassword(RoleName.ADMIN, email);
		admin.setMobileNumber(mobile);
		em.flush();

		loginWithOtp();
		assertThat(userByMobile().getId()).isNotEqualTo(admin.getId());
		assertThat(userByMobile().getRoles()).containsExactly(RoleName.CUSTOMER);
		requestLogin(true).andExpect(status().isConflict());
	}

	private User userWithPassword(RoleName role, String email) {
		User user = new User();
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode("Secret@1"));
		user.addRole(roles.findByName(role).orElseThrow());
		return users.saveAndFlush(user);
	}

	private ResultActions adminLogin(String email, String password) throws Exception {
		return postJson(ApiUrls.ADMIN_LOGIN, Map.of("email", email, "password", password));
	}

	private Map<String, String> loginWithOtp() throws Exception {
		postJson(ApiUrls.SEND_OTP, Map.of("mobileNumber", mobile)).andExpect(status().isOk());
		return tokens(verifyOtp("1234").andExpect(status().isOk()));
	}

	private ResultActions verifyOtp(String otp) throws Exception {
		return postJson(ApiUrls.VERIFY_OTP, Map.of("mobileNumber", mobile, "otp", otp));
	}

	private ResultActions refresh(String token) throws Exception {
		return postJson(ApiUrls.REFRESH_TOKEN, Map.of("refreshToken", token));
	}

	private Map<String, String> tokens(ResultActions result) throws Exception {
		String body = result.andReturn().getResponse().getContentAsString();
		em.flush();
		return Map.of("accessToken", JsonPath.read(body, "$.data.accessToken"),
				"refreshToken", JsonPath.read(body, "$.data.refreshToken"));
	}

	private ResultActions postJson(String url, Map<String, String> fields) throws Exception {
		String body = fields.entrySet().stream()
				.map(field -> "\"%s\":\"%s\"".formatted(field.getKey(), field.getValue()))
				.collect(Collectors.joining(",", "{", "}"));
		return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private User userByMobile() {
		return users.findByMobileNumberAndMobileVerifiedTrueAndStatusNot(mobile, UserStatus.DELETED).orElseThrow();
	}

	private String login() throws Exception {
		String body = requestLogin(true).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.email").exists())
				.andReturn().getResponse().getContentAsString();
		em.flush();
		return JsonPath.read(body, "$.data.accessToken");
	}

	private ResultActions requestLogin(boolean emailVerified) throws Exception {
		when(googleTokenVerifier.verify(any())).thenReturn(Jwt.withTokenValue("token").header("alg", "RS256")
				.subject(googleId)
				.claim("email", email)
				.claim("email_verified", emailVerified)
				.claim("name", "Test User")
				.build());
		return mvc.perform(post(ApiUrls.GOOGLE_LOGIN).contentType(MediaType.APPLICATION_JSON)
				.content("{\"idToken\":\"token\"}"));
	}

	/** An unknown URL gives 404 to logged-in users and 401 to everyone else. */
	private void expectLoggedIn(String token, boolean loggedIn) throws Exception {
		mvc.perform(get("/no-such-url").header("Authorization", "Bearer " + token))
				.andExpect(status().is(loggedIn ? 404 : 401))
				.andExpect(jsonPath("$.isSuccess").value(false));
	}

	private User currentUser() {
		List<User> found = users.findByGoogleIdAndStatusNot(googleId, UserStatus.DELETED).stream().toList();
		assertThat(found).hasSize(1);
		return found.getFirst();
	}

}
