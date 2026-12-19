package net.booksaloon.onboarding_service.controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.security.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Signs everyone up and in through the real login endpoints, like the app will. */
@SpringBootTest(properties = "app.otp.dummy-code=1234")
@AutoConfigureMockMvc
@Transactional
class OwnerControllerTests {

	private static final String SHOPS = ApiUrls.OWNER_SHOPS;

	/** Only the first bytes of a PNG, which is all the backend checks. */
	private static final byte[] PNG = "\u0089PNG\r\n\u001A\n".getBytes(StandardCharsets.ISO_8859_1);

	private final String ownerMobile = mobile();
	private final String staffMobile = mobile();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private EntityManager em;

	@MockitoBean
	private GoogleTokenVerifier googleTokenVerifier;

	@MockitoBean
	private Cloudinary cloudinary;

	@Test
	void loggingInWithAnotherRoleAddsIt() throws Exception {
		String id = userId(otpLogin(ownerMobile, null).andExpect(roles("CUSTOMER")));
		String customer = token(otpLogin(ownerMobile, "CUSTOMER").andExpect(roles("CUSTOMER")));
		call(customer, "POST", SHOPS, shop("Glow", null)).andExpect(status().isForbidden());

		String owner = token(otpLogin(ownerMobile, "SHOP_OWNER").andExpect(roles("CUSTOMER", "SHOP_OWNER"))
				.andExpect(jsonPath("$.data.user.id").value(id)));
		call(owner, "POST", SHOPS, shop("Glow", null)).andExpect(status().isCreated());
		otpLogin(ownerMobile, "CUSTOMER").andExpect(roles("CUSTOMER", "SHOP_OWNER"));
		otpLogin(ownerMobile, null).andExpect(roles("CUSTOMER", "SHOP_OWNER"));

		String email = "owner-%s@example.com".formatted(UUID.randomUUID());
		googleLogin(email, "SHOP_OWNER").andExpect(status().isOk()).andExpect(roles("SHOP_OWNER"));
		googleLogin(email, "CUSTOMER").andExpect(roles("CUSTOMER", "SHOP_OWNER"));
	}

	@Test
	void nobodyCanMakeThemselvesAdminOrStaff() throws Exception {
		String email = "x-%s@example.com".formatted(UUID.randomUUID());
		for (String role : new String[] { "ADMIN", "STAFF", "BOSS" }) {
			int expected = role.equals("STAFF") ? 403 : 400;
			otpLogin(ownerMobile, role).andExpect(status().is(expected));
			googleLogin(email, role).andExpect(status().is(expected));
		}
		assertThat(em.createQuery("select count(u) from User u where u.mobileNumber = :mobile or u.email = :email",
				Long.class).setParameter("mobile", ownerMobile).setParameter("email", email).getSingleResult()).isZero();

		otpLogin(ownerMobile, "CUSTOMER").andExpect(status().isOk());
		otpLogin(ownerMobile, "STAFF").andExpect(status().isForbidden());
		otpLogin(ownerMobile, "ADMIN").andExpect(status().isBadRequest());
		otpLogin(ownerMobile, null).andExpect(roles("CUSTOMER"));
	}

	@Test
	void customerCanAlsoBecomeStaff() throws Exception {
		String owner = token(otpLogin(ownerMobile, "SHOP_OWNER"));
		String staffUrl = SHOPS + "/" + id(call(owner, "POST", SHOPS, shop("Glow", null))) + "/staff";
		String id = userId(otpLogin(staffMobile, "CUSTOMER"));

		call(owner, "POST", staffUrl, staff("Sam", "mobileNumber", staffMobile)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").value(id))
				.andExpect(jsonPath("$.data.mobileNumber").isEmpty());
		otpLogin(staffMobile, "STAFF").andExpect(status().isOk()).andExpect(roles("CUSTOMER", "STAFF"));

		// Their number is how they log in to their customer account, so the owner cannot change it.
		call(owner, "PUT", staffUrl + "/" + id, staff("Sam", "mobileNumber", mobile()))
				.andExpect(status().isConflict());
		String other = token(otpLogin(mobile(), "SHOP_OWNER"));
		String otherShop = id(call(other, "POST", SHOPS, shop("Other", null)));
		call(other, "POST", SHOPS + "/" + otherShop + "/staff", staff("Sam", "mobileNumber", staffMobile))
				.andExpect(status().isConflict());

		call(owner, "DELETE", staffUrl + "/" + id, null).andExpect(status().isOk());
		call(owner, "GET", staffUrl, null).andExpect(jsonPath("$.data.length()").value(0));
		otpLogin(staffMobile, null).andExpect(roles("CUSTOMER")).andExpect(jsonPath("$.data.user.id").value(id));
		otpLogin(staffMobile, "STAFF").andExpect(status().isForbidden());
	}

	@Test
	void ownerCreatesShopAndStaffAndStaffCanLogIn() throws Exception {
		String owner = token(otpLogin(ownerMobile, "SHOP_OWNER"));
		String shop = id(call(owner, "POST", SHOPS, shop("Glow", null)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("PENDING"))
				.andExpect(jsonPath("$.data.owner.name").value(ownerMobile)));
		call(owner, "GET", SHOPS, null).andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].id").value(shop));
		call(owner, "PUT", SHOPS + "/" + shop, shop("Glow 2", null)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Glow 2"));

		String staffUrl = SHOPS + "/" + shop + "/staff";
		String staffEmail = "staff-%s@example.com".formatted(UUID.randomUUID());
		call(owner, "POST", staffUrl, "{\"fullName\":\"No contact\"}").andExpect(status().isBadRequest());
		String byMobile = id(call(owner, "POST", staffUrl, staff("Sam", "mobileNumber", staffMobile))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.mobileNumber").value(staffMobile)));
		call(owner, "POST", staffUrl, staff("Copy", "mobileNumber", staffMobile)).andExpect(status().isConflict());
		String byEmail = id(call(owner, "POST", staffUrl, staff("Eva", "email", staffEmail))
				.andExpect(status().isCreated()));

		// They log in like anyone else and get the account the owner made.
		String staffToken = token(otpLogin(staffMobile, "STAFF")
				.andExpect(jsonPath("$.data.user.id").value(byMobile))
				.andExpect(roles("STAFF")));
		String emailToken = token(googleLogin(staffEmail, null).andExpect(jsonPath("$.data.user.id").value(byEmail))
				.andExpect(roles("STAFF")));

		// Only the owner may change the shop and its staff.
		call(staffToken, "PUT", SHOPS + "/" + shop, shop("Mine now", null)).andExpect(status().isForbidden());
		call(staffToken, "POST", SHOPS, shop("Mine too", null)).andExpect(status().isForbidden());
		call(staffToken, "POST", staffUrl, staff("Friend", "mobileNumber", mobile())).andExpect(status().isForbidden());
		call(staffToken, "DELETE", staffUrl + "/" + byEmail, null).andExpect(status().isForbidden());

		call(owner, "PUT", staffUrl + "/" + byMobile, staff("Samir", "mobileNumber", staffMobile))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.fullName").value("Samir"));

		// Staff who also become an owner get their own shops, not their employer's.
		otpLogin(staffMobile, "SHOP_OWNER").andExpect(roles("STAFF", "SHOP_OWNER"));
		call(staffToken, "POST", SHOPS, shop("My own", null)).andExpect(status().isCreated());
		call(staffToken, "PUT", SHOPS + "/" + shop, shop("Mine now", null)).andExpect(status().isNotFound());
		call(staffToken, "GET", staffUrl, null).andExpect(status().isNotFound());

		call(owner, "DELETE", staffUrl + "/" + byEmail, null).andExpect(status().isOk());
		call(owner, "GET", staffUrl, null).andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].id").value(byMobile));
		call(emailToken, "GET", SHOPS, null).andExpect(status().isUnauthorized());
	}

	@Test
	void ownersCannotReachEachOthersShops() throws Exception {
		String owner = token(otpLogin(ownerMobile, "SHOP_OWNER"));
		String shop = id(call(owner, "POST", SHOPS, shop("Glow", null)));
		String staff = id(call(owner, "POST", SHOPS + "/" + shop + "/staff",
				staff("Sam", "mobileNumber", staffMobile)));
		var otherLogin = otpLogin(mobile(), "SHOP_OWNER");
		String other = token(otherLogin);
		String otherShop = id(call(other, "POST", SHOPS, shop("Other", null)));

		call(other, "GET", SHOPS, null).andExpect(jsonPath("$.data.length()").value(1));
		call(other, "GET", SHOPS + "/" + shop, null).andExpect(status().isNotFound());
		call(other, "PUT", SHOPS + "/" + shop, shop("Stolen", null)).andExpect(status().isNotFound());
		call(other, "GET", SHOPS + "/" + shop + "/staff", null).andExpect(status().isNotFound());
		call(other, "POST", SHOPS + "/" + shop + "/staff", staff("Spy", "mobileNumber", mobile()))
				.andExpect(status().isNotFound());
		// Their own shop in the URL does not help with someone else's staff.
		call(other, "DELETE", SHOPS + "/" + otherShop + "/staff/" + staff, null).andExpect(status().isNotFound());
		call(other, "PUT", SHOPS + "/" + otherShop + "/staff/" + staff, staff("Mine", "mobileNumber", mobile()))
				.andExpect(status().isNotFound());
		call(other, "POST", SHOPS, shop("Branch", shop)).andExpect(status().isNotFound());

		// An owner id in the request is ignored.
		String otherId = JsonPath.read(otherLogin.andReturn().getResponse().getContentAsString(), "$.data.user.id");
		call(owner, "PUT", SHOPS + "/" + shop, shop("Glow", null).replaceFirst("\\{", "{\"ownerId\":\"" + otherId + "\","))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.owner.name").value(ownerMobile));
	}

	@Test
	void ownerManagesShopImages() throws Exception {
		Uploader uploader = mock(Uploader.class);
		when(cloudinary.uploader()).thenReturn(uploader);
		when(uploader.upload(any(), anyMap())).thenAnswer(call -> Map.of("secure_url",
				"https://res.cloudinary.com/x/%s/%s.png".formatted(((Map<?, ?>) call.getArgument(1)).get("folder"), UUID.randomUUID())));
		String owner = token(otpLogin(ownerMobile, "SHOP_OWNER"));
		String other = token(otpLogin(mobile(), "SHOP_OWNER"));
		String shop = id(call(owner, "POST", SHOPS, shop("Glow", null)));
		call(owner, "POST", SHOPS + "/" + shop + "/staff", staff("Sam", "mobileNumber", staffMobile));
		String staff = token(otpLogin(staffMobile, null));
		String url = SHOPS + "/" + shop + "/images";

		String first = id(upload(owner, url, PNG).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.displayOrder").value(0))
				.andExpect(jsonPath("$.data.imageUrl").value(containsString("booksaloon/shops/" + shop))));
		String second = id(upload(owner, url, PNG).andExpect(jsonPath("$.data.displayOrder").value(1)));

		upload(owner, url, "<svg onload='alert(1)'/>".getBytes()).andExpect(status().isBadRequest());
		upload(owner, url, new byte[0]).andExpect(status().isBadRequest());
		mvc.perform(multipart(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + owner))
				.andExpect(status().isBadRequest());
		upload(staff, url, PNG).andExpect(status().isForbidden());
		upload(other, url, PNG).andExpect(status().isNotFound());
		call(other, "DELETE", url + "/" + first, null).andExpect(status().isNotFound());
		call(staff, "DELETE", url + "/" + first, null).andExpect(status().isForbidden());

		call(owner, "PUT", url, "{\"imageIds\":[\"%s\",\"%s\"]}".formatted(second, first)).andExpect(status().isOk());
		call(owner, "GET", SHOPS + "/" + shop, null).andExpect(jsonPath("$.data.images[0].id").value(second));
		call(owner, "DELETE", url + "/" + first, null).andExpect(status().isOk());
		call(owner, "GET", SHOPS + "/" + shop, null).andExpect(jsonPath("$.data.images.length()").value(1));

		for (int i = 1; i < 10; i++) {
			upload(owner, url, PNG).andExpect(status().isCreated());
		}
		upload(owner, url, PNG).andExpect(status().isConflict());

		call(owner, "DELETE", url + "/" + second, null).andExpect(status().isOk());
		when(uploader.upload(any(), anyMap())).thenThrow(new RuntimeException("api_secret mismatch"));
		upload(owner, url, PNG).andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("Could not save the image. Please try again later"));
	}

	@Test
	void customersHaveNoOwnerAccess() throws Exception {
		String customer = token(otpLogin(ownerMobile, null));
		call(customer, "GET", SHOPS, null).andExpect(status().isForbidden());
		call(customer, "POST", SHOPS, shop("Glow", null)).andExpect(status().isForbidden());
		mvc.perform(request(HttpMethod.GET, SHOPS)).andExpect(status().isUnauthorized());
	}

	private ResultActions otpLogin(String mobile, String role) throws Exception {
		call(null, "POST", ApiUrls.SEND_OTP, "{\"mobileNumber\":\"%s\"}".formatted(mobile)).andExpect(status().isOk());
		return call(null, "POST", ApiUrls.VERIFY_OTP,
				"{\"mobileNumber\":\"%s\",\"otp\":\"1234\"%s}".formatted(mobile, roleField(role)));
	}

	private ResultActions googleLogin(String email, String role) throws Exception {
		when(googleTokenVerifier.verify(any())).thenReturn(Jwt.withTokenValue("token").header("alg", "RS256")
				.subject("google-" + email).claim("email", email).claim("email_verified", true).build());
		return call(null, "POST", ApiUrls.GOOGLE_LOGIN, "{\"idToken\":\"token\"%s}".formatted(roleField(role)));
	}

	private static String roleField(String role) {
		return role == null ? "" : ",\"role\":\"%s\"".formatted(role);
	}

	private static String shop(String name, String parentShopId) {
		return """
				{"name":"%s","contactNumber":"020 1234567","category":"SALON","shopType":"UNISEX","parentShopId":%s,
				"address":{"line1":"1 Road","city":"Pune","state":"Maharashtra","postalCode":"411001","country":"India"}}"""
				.formatted(name, parentShopId == null ? null : "\"" + parentShopId + "\"");
	}

	private static String staff(String name, String contactField, String contact) {
		return "{\"fullName\":\"%s\",\"%s\":\"%s\"}".formatted(name, contactField, contact);
	}

	private ResultActions call(String token, String method, String url, String body) throws Exception {
		var builder = request(HttpMethod.valueOf(method), url);
		if (token != null) {
			builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
		}
		if (body != null) {
			builder.contentType(MediaType.APPLICATION_JSON).content(body);
		}
		ResultActions result = mvc.perform(builder);
		em.flush();
		em.clear();
		return result;
	}

	private ResultActions upload(String token, String url, byte[] content) throws Exception {
		ResultActions result = mvc.perform(multipart(url).file(new MockMultipartFile("file", "a.png", "image/png", content))
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
		em.flush();
		em.clear();
		return result;
	}

	private static String id(ResultActions result) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.data.id");
	}

	private static String userId(ResultActions result) throws Exception {
		return JsonPath.read(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
				"$.data.user.id");
	}

	private static ResultMatcher roles(String... roles) {
		return jsonPath("$.data.user.roles").value(containsInAnyOrder(roles));
	}

	private static String token(ResultActions result) throws Exception {
		return JsonPath.read(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
				"$.data.accessToken");
	}

	private static String mobile() {
		return "+9100" + ThreadLocalRandom.current().nextLong(10_000_000L, 99_999_999L);
	}

}
