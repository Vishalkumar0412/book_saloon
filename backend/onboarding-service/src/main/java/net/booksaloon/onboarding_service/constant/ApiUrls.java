package net.booksaloon.onboarding_service.constant;

/** Every URL in the app is defined here. Controllers and SecurityConfig must use these constants. */
public final class ApiUrls {

	/** Prefix for all API endpoints, e.g. {@code SHOPS = API_V1 + "/shops"}. */
	public static final String API_V1 = "/api/v1";

	public static final String HEALTH = API_V1 + "/health";
	public static final String GOOGLE_LOGIN = API_V1 + "/auth/google";
	public static final String ADMIN_LOGIN = API_V1 + "/auth/admin/login";
	public static final String SEND_OTP = API_V1 + "/auth/otp/send";
	public static final String VERIFY_OTP = API_V1 + "/auth/otp/verify";
	public static final String REFRESH_TOKEN = API_V1 + "/auth/refresh";

	/** Everything below this needs the ADMIN role, see SecurityConfig. */
	private static final String ADMIN = API_V1 + "/admin";
	public static final String ADMIN_ALL = ADMIN + "/**";
	public static final String ADMIN_DASHBOARD = ADMIN + "/dashboard";
	public static final String ADMIN_AUDIT_LOGS = ADMIN + "/audit-logs";
	public static final String ADMIN_MIGRATIONS = ADMIN + "/migrations";
	public static final String ADMIN_USERS = ADMIN + "/users";
	public static final String ADMIN_USER = ADMIN_USERS + "/{id}";
	public static final String ADMIN_USER_STATUS = ADMIN_USER + "/status";
	public static final String ADMIN_SHOPS = ADMIN + "/shops";
	public static final String ADMIN_SHOP = ADMIN_SHOPS + "/{id}";
	public static final String ADMIN_SHOP_STATUS = ADMIN_SHOP + "/status";
	public static final String ADMIN_SHOP_OPEN = ADMIN_SHOP + "/open";
	public static final String ADMIN_SHOP_TIMINGS = ADMIN_SHOP + "/timings";
	public static final String ADMIN_SHOP_SERVICES = ADMIN_SHOP + "/services";
	public static final String ADMIN_SHOP_SERVICE = ADMIN_SHOP_SERVICES + "/{serviceId}";
	public static final String ADMIN_SHOP_IMAGES = ADMIN_SHOP + "/images";
	public static final String ADMIN_SHOP_IMAGE = ADMIN_SHOP_IMAGES + "/{imageId}";

	/** Everything below this needs the SHOP_OWNER role, see SecurityConfig. */
	private static final String OWNER = API_V1 + "/owner";
	public static final String OWNER_ALL = OWNER + "/**";
	public static final String OWNER_SHOPS = OWNER + "/shops";
	public static final String OWNER_SHOP = OWNER_SHOPS + "/{id}";
	public static final String OWNER_SHOP_STAFF = OWNER_SHOP + "/staff";
	public static final String OWNER_SHOP_STAFF_MEMBER = OWNER_SHOP_STAFF + "/{staffId}";
	public static final String OWNER_SHOP_IMAGES = OWNER_SHOP + "/images";
	public static final String OWNER_SHOP_IMAGE = OWNER_SHOP_IMAGES + "/{imageId}";

	public static final String ERROR = "/error";

	public static final String SWAGGER_UI_PAGE = "/swagger-ui.html";
	public static final String SWAGGER_UI = "/swagger-ui/**";
	public static final String API_DOCS = "/v3/api-docs";
	public static final String API_DOCS_YAML = "/v3/api-docs.yaml";
	public static final String API_DOCS_ALL = "/v3/api-docs/**";

	private ApiUrls() {
	}

	/** URLs that work without login. Everything else requires it. */
	public static String[] publicUrls() {
		return new String[] { HEALTH, GOOGLE_LOGIN, ADMIN_LOGIN, SEND_OTP, VERIFY_OTP, REFRESH_TOKEN, ERROR, SWAGGER_UI_PAGE, SWAGGER_UI, API_DOCS, API_DOCS_YAML,
				API_DOCS_ALL };
	}

}
