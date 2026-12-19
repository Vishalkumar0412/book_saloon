package net.booksaloon.onboarding_service.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import net.booksaloon.onboarding_service.constant.ApiUrls;
import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.entity.ShopImage;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.repository.RoleRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN")
class AdminControllerTests {

	private static final String USERS = ApiUrls.ADMIN_USERS;
	private static final String SHOPS = ApiUrls.ADMIN_SHOPS;

	/** Makes names and contacts unique, because the database may already hold other data. */
	private final String tag = UUID.randomUUID().toString().substring(0, 8);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private EntityManager em;

	@Autowired
	private UserRepository users;

	@Autowired
	private RoleRepository roles;

	@Test
	@WithMockUser(roles = "SHOP_OWNER")
	void otherRolesAreForbidden() throws Exception {
		for (String url : List.of(USERS, SHOPS, ApiUrls.ADMIN_DASHBOARD, ApiUrls.ADMIN_AUDIT_LOGS,
				ApiUrls.ADMIN_MIGRATIONS)) {
			call("GET", url, null).andExpect(status().isForbidden());
		}
	}

	@Test
	@WithAnonymousUser
	void loginIsRequired() throws Exception {
		call("GET", USERS, null).andExpect(status().isUnauthorized());
	}

	@Test
	void managesUsers() throws Exception {
		String id = createUser("Asha 100%", "SHOP_OWNER", null);
		createUser("Asha other", "CUSTOMER", null);

		call("GET", USERS + "?search=asha 100%25&role=SHOP_OWNER", null).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[*].id").value(hasItem(id)))
				.andExpect(jsonPath("$.data.items[?(@.fullName == 'Asha other')]").isEmpty());

		call("PUT", USERS + "/" + id, user("Renamed", "CUSTOMER", null)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.fullName").value("Renamed"))
				.andExpect(jsonPath("$.data.roles").value(contains("CUSTOMER")));
		call("PATCH", USERS + "/" + id + "/status", "{\"status\":\"SUSPENDED\"}").andExpect(status().isOk());
		call("GET", USERS + "?status=SUSPENDED&search=Renamed", null)
				.andExpect(jsonPath("$.data.items[*].id").value(hasItem(id)));
		call("DELETE", USERS + "/" + id, null).andExpect(status().isOk());
		call("PUT", USERS + "/" + id, user("Again", "CUSTOMER", null)).andExpect(status().isNotFound());
	}

	@Test
	void givesAndTakesAwayRoles() throws Exception {
		String owner = createUser("Owner", "SHOP_OWNER", null);
		String shop = createShop("Glow", owner, null);
		String url = USERS + "/" + owner;

		call("PUT", url, user("Owner", "CUSTOMER", null)).andExpect(status().isConflict());
		call("PUT", url, user("Owner", "SHOP_OWNER,CUSTOMER,STAFF", shop)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.roles").value(containsInAnyOrder("SHOP_OWNER", "CUSTOMER", "STAFF")))
				.andExpect(jsonPath("$.data.shop.id").value(shop));
		for (String role : List.of("SHOP_OWNER", "CUSTOMER", "STAFF")) {
			call("GET", USERS + "?search=" + tag + "&role=" + role, null)
					.andExpect(jsonPath("$.data.totalItems").value(1))
					.andExpect(jsonPath("$.data.items[0].roles.length()").value(3));
		}

		call("PUT", url, user("Owner", "SHOP_OWNER", null)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.roles").value(contains("SHOP_OWNER")))
				.andExpect(jsonPath("$.data.shop").isEmpty());
		call("GET", USERS + "?search=" + tag + "&role=STAFF", null)
				.andExpect(jsonPath("$.data.totalItems").value(0));
		// A role that was taken away can be given back.
		call("PUT", url, user("Owner", "SHOP_OWNER,CUSTOMER", null)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.roles.length()").value(2));
	}

	@Test
	void rejectsInvalidUsers() throws Exception {
		createUser("First", "CUSTOMER", null);
		String sameEmail = "{\"fullName\":\"B\",\"roles\":[\"CUSTOMER\"],\"email\":\"FIRST-%s@example.com\"}".formatted(tag);
		call("POST", USERS, sameEmail).andExpect(status().isConflict());
		call("POST", USERS, "{\"fullName\":\"B\",\"roles\":[\"CUSTOMER\"]}").andExpect(status().isBadRequest());
		call("POST", USERS, "{\"fullName\":\"\",\"email\":\"x\"}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.data.fullName").exists()).andExpect(jsonPath("$.data.email").exists())
				.andExpect(jsonPath("$.data.roles").exists());
		call("POST", USERS, user("Staff without shop", "STAFF", null)).andExpect(status().isBadRequest());
		call("POST", USERS, user("New admin", "ADMIN", null)).andExpect(status().isBadRequest());
		call("POST", USERS, user("Hidden admin", "CUSTOMER,ADMIN", null)).andExpect(status().isBadRequest());
		call("POST", USERS, user("No role", "CUSTOMER", null).replace("\"CUSTOMER\"", ""))
				.andExpect(status().isBadRequest());
		call("POST", USERS, user("Null role", "CUSTOMER", null).replace("\"CUSTOMER\"", "null"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void adminAccountsCannotBeChanged() throws Exception {
		User admin = new User();
		admin.setEmail("admin-" + tag + "@example.com");
		admin.addRole(roles.findByName(RoleName.ADMIN).orElseThrow());
		users.saveAndFlush(admin);

		call("DELETE", USERS + "/" + admin.getId(), null).andExpect(status().isForbidden());
		call("PUT", USERS + "/" + admin.getId(), user("Hacked", "CUSTOMER", null)).andExpect(status().isForbidden());
		call("PATCH", USERS + "/" + admin.getId() + "/status", "{\"status\":\"SUSPENDED\"}")
				.andExpect(status().isForbidden());
	}

	@Test
	void changingTheEmailRemovesItsVerification() throws Exception {
		String id = createUser("Verified", "CUSTOMER", null);
		users.findById(UUID.fromString(id)).orElseThrow().setEmailVerified(true);
		em.flush();

		call("PUT", USERS + "/" + id, user("Verified", "CUSTOMER", null))
				.andExpect(jsonPath("$.data.isEmailVerified").value(true));
		call("PUT", USERS + "/" + id, user("Changed", "CUSTOMER", null))
				.andExpect(jsonPath("$.data.isEmailVerified").value(false));
	}

	@Test
	void managesShopFromApprovalToDeletion() throws Exception {
		String owner = createUser("Owner", "SHOP_OWNER", null);
		String shop = createShop("Glow", owner, null);
		String url = SHOPS + "/" + shop;
		String staff = createUser("Helper", "STAFF", shop);

		call("PATCH", url + "/open", "{\"isOpen\":true}").andExpect(status().isConflict());
		call("PATCH", url + "/status", "{\"status\":\"ACTIVE\"}").andExpect(status().isOk());
		call("PATCH", url + "/open", "{\"isOpen\":true}").andExpect(status().isOk());
		call("PUT", url, shop("Glow 2", owner, null)).andExpect(status().isOk());

		call("PUT", url + "/timings", """
				{"timings":[{"dayOfWeek":"TUESDAY","isClosed":true},
				{"dayOfWeek":"MONDAY","isClosed":false,"opensAt":"09:00","closesAt":"20:30"}]}""")
				.andExpect(status().isOk());
		call("PUT", url + "/timings", "{\"timings\":[{\"dayOfWeek\":\"MONDAY\",\"isClosed\":false}]}")
				.andExpect(status().isBadRequest());
		call("POST", url + "/services", service("Haircut", "250.50")).andExpect(status().isCreated());
		call("POST", url + "/services", service("Free", "-1")).andExpect(status().isBadRequest());
		// Admins cannot add images, so save them directly
		String first = saveImage(shop, 0);
		String second = saveImage(shop, 1);
		call("POST", url + "/images", "{\"imageUrl\":\"https://example.com/a.jpg\"}")
				.andExpect(status().isMethodNotAllowed());
		call("PUT", url + "/images", imageOrder(second)).andExpect(status().isConflict());
		call("PUT", url + "/images", imageOrder(second, second)).andExpect(status().isConflict());
		call("PUT", url + "/images", imageOrder(second, first)).andExpect(status().isOk());

		String body = call("GET", url, null).andExpect(jsonPath("$.data.name").value("Glow 2"))
				.andExpect(jsonPath("$.data.isOpen").value(true))
				.andExpect(jsonPath("$.data.timings[0].dayOfWeek").value("MONDAY"))
				.andExpect(jsonPath("$.data.timings[0].closesAt").value("20:30:00"))
				.andExpect(jsonPath("$.data.services[0].price").value(250.5))
				.andExpect(jsonPath("$.data.staff[0].id").value(staff))
				.andReturn().getResponse().getContentAsString();
		String service = JsonPath.read(body, "$.data.services[0].id");
		assertThat(JsonPath.<List<String>>read(body, "$.data.images[*].id")).containsExactly(second, first);
		call("PUT", url + "/services/" + service, service("Trim", "100")).andExpect(status().isOk());
		call("DELETE", url + "/services/" + service, null).andExpect(status().isOk());
		call("DELETE", url + "/services/" + service, null).andExpect(status().isNotFound());
		call("DELETE", url + "/images/" + first, null).andExpect(status().isOk());
		call("PUT", url + "/images", imageOrder(second, first)).andExpect(status().isConflict());
		call("DELETE", url + "/images/" + second, null).andExpect(status().isOk());

		call("DELETE", USERS + "/" + owner, null).andExpect(status().isConflict());
		call("DELETE", url, null).andExpect(status().isOk());
		call("GET", url, null).andExpect(jsonPath("$.data.status").value("DELETED"))
				.andExpect(jsonPath("$.data.isOpen").value(false))
				.andExpect(jsonPath("$.data.services").isEmpty()).andExpect(jsonPath("$.data.images").isEmpty())
				.andExpect(jsonPath("$.data.staff").isEmpty());
		call("GET", SHOPS + "?search=" + tag, null).andExpect(jsonPath("$.data.totalItems").value(0));
		call("GET", SHOPS + "?status=DELETED&search=" + tag, null)
				.andExpect(jsonPath("$.data.totalItems").value(1));
		call("DELETE", USERS + "/" + owner, null).andExpect(status().isOk());
	}

	@Test
	void branchesGoOneLevelDeep() throws Exception {
		String owner = createUser("Owner", "SHOP_OWNER", null);
		String customer = createUser("Customer", "CUSTOMER", null);
		String main = createShop("Main", owner, null);
		String branch = createShop("Branch", owner, main);

		call("POST", SHOPS, shop("Sub-branch", owner, branch)).andExpect(status().isBadRequest());
		call("PUT", SHOPS + "/" + main, shop("Main", owner, main)).andExpect(status().isBadRequest());
		call("POST", SHOPS, shop("Wrong owner", customer, null)).andExpect(status().isBadRequest());
		call("GET", SHOPS + "/" + main, null).andExpect(jsonPath("$.data.branches[0].id").value(branch));
		call("DELETE", SHOPS + "/" + main, null).andExpect(status().isConflict());
	}

	@Test
	void showsDashboardAndAuditLog() throws Exception {
		String id = createUser("Logged", "CUSTOMER", null);

		call("GET", ApiUrls.ADMIN_DASHBOARD, null).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.shopsByStatus.PENDING").isNumber())
				.andExpect(jsonPath("$.data.usersByRole.CUSTOMER").isNumber());
		call("GET", ApiUrls.ADMIN_AUDIT_LOGS + "?entityType=User&action=CREATED&entityId=" + id, null)
				.andExpect(jsonPath("$.data.totalItems").value(1))
				.andExpect(jsonPath("$.data.items[0].actor").value("user"))
				.andExpect(jsonPath("$.data.items[0].changes.fullName").value("Logged"));
		call("GET", ApiUrls.ADMIN_AUDIT_LOGS + "?size=1000", null).andExpect(status().isBadRequest());
	}

	@Test
	void showsMigrations() throws Exception {
		call("GET", ApiUrls.ADMIN_MIGRATIONS, null).andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].version").value("1"))
				.andExpect(jsonPath("$.data[0].state").value("SUCCESS"))
				.andExpect(jsonPath("$.data[0].installedOn").isNotEmpty())
				.andExpect(jsonPath("$.data[?(@.state != 'SUCCESS')]").isEmpty());
	}

	private String saveImage(String shopId, int displayOrder) {
		ShopImage image = new ShopImage();
		image.setShop(em.getReference(Shop.class, UUID.fromString(shopId)));
		image.setImageUrl("https://example.com/%d.jpg".formatted(displayOrder));
		image.setDisplayOrder(displayOrder);
		em.persist(image);
		return image.getId().toString();
	}

	private String imageOrder(String... ids) {
		return "{\"imageIds\":[\"%s\"]}".formatted(String.join("\",\"", ids));
	}

	private String createUser(String name, String role, String shopId) throws Exception {
		return id(call("POST", USERS, user(name, role, shopId)).andExpect(status().isCreated()));
	}

	private String createShop(String name, String ownerId, String parentShopId) throws Exception {
		return id(call("POST", SHOPS, shop(name, ownerId, parentShopId)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("PENDING")));
	}

	/** Separate several roles with commas. */
	private String user(String name, String roles, String shopId) {
		return "{\"fullName\":\"%s\",\"email\":\"%s-%s@example.com\",\"roles\":[\"%s\"],\"shopId\":%s}"
				.formatted(name, name.replaceAll("[^A-Za-z]", "").toLowerCase(), tag, roles.replace(",", "\",\""), quote(shopId));
	}

	private String shop(String name, String ownerId, String parentShopId) {
		return """
				{"name":"%s","contactNumber":"020 1234567","category":"SALON","shopType":"UNISEX","ownerId":"%s",
				"parentShopId":%s,"address":{"line1":"1 Test Road","city":"City %s","state":"Maharashtra",
				"postalCode":"411001","country":"India"}}""".formatted(name, ownerId, quote(parentShopId), tag);
	}

	private static String service(String name, String price) {
		return "{\"name\":\"%s\",\"price\":%s,\"durationMinutes\":30,\"status\":\"ACTIVE\"}".formatted(name, price);
	}

	private static String quote(String value) {
		return value == null ? "null" : "\"" + value + "\"";
	}

	private static String id(ResultActions result) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.data.id");
	}

	/** Clears the session afterwards, so the next call reads from the database like a real request. */
	private ResultActions call(String method, String url, String body) throws Exception {
		var builder = request(HttpMethod.valueOf(method), java.net.URI.create(url.replace(" ", "%20")));
		if (body != null) {
			builder.contentType(MediaType.APPLICATION_JSON).content(body);
		}
		ResultActions result = mvc.perform(builder);
		// The test's transaction outlives the request, so log the user in again for the audit log.
		SecurityContextHolder.setContext(TestSecurityContextHolder.getContext());
		em.flush();
		em.clear();
		return result;
	}

}
