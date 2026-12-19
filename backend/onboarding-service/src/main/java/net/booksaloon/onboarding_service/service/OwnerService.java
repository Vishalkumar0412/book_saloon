package net.booksaloon.onboarding_service.service;

import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.dto.requestDto.ShopRequest;
import net.booksaloon.onboarding_service.dto.requestDto.StaffRequest;
import net.booksaloon.onboarding_service.dto.requestDto.UserRequest;
import net.booksaloon.onboarding_service.dto.responseDto.ShopDetailResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopImageResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopSummaryResponse;
import net.booksaloon.onboarding_service.dto.responseDto.StaffResponse;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.exception.ApiException;
import net.booksaloon.onboarding_service.repository.RoleRepository;
import net.booksaloon.onboarding_service.repository.ShopImageRepository;
import net.booksaloon.onboarding_service.repository.ShopRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Lets shop owners manage their own shops, images and staff. Every method first checks that the shop is
 * theirs; the rest is the same as for admins.
 */
@Service
@RequiredArgsConstructor
public class OwnerService {

	private static final int MAX_IMAGES = 10;

	private final ShopRepository shopRepository;
	private final ShopImageRepository shopImageRepository;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final AdminShopService adminShopService;
	private final AdminUserService adminUserService;
	private final ImageStorageService imageStorageService;

	@Transactional(readOnly = true)
	public List<ShopSummaryResponse> shops(UUID ownerId) {
		return shopRepository.findByOwnerIdAndStatusNotOrderByCreatedAt(ownerId, ShopStatus.DELETED).stream()
				.map(ShopSummaryResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public ShopDetailResponse shop(UUID ownerId, UUID shopId) {
		checkOwnShop(ownerId, shopId);
		return adminShopService.get(shopId);
	}

	/** The shop is PENDING until an admin approves it. */
	@Transactional
	public ShopDetailResponse createShop(UUID ownerId, ShopRequest request) {
		return adminShopService.create(forOwner(ownerId, request));
	}

	@Transactional
	public ShopDetailResponse updateShop(UUID ownerId, UUID shopId, ShopRequest request) {
		checkOwnShop(ownerId, shopId);
		return adminShopService.update(shopId, forOwner(ownerId, request));
	}

	@Transactional(readOnly = true)
	public List<StaffResponse> staff(UUID ownerId, UUID shopId) {
		checkOwnShop(ownerId, shopId);
		return userRepository.findByShopIdAndStatusNotOrderByCreatedAt(shopId, UserStatus.DELETED).stream()
				.map(StaffResponse::from).toList();
	}

	/** Someone who already uses the app, e.g. as a customer, keeps their account and also becomes staff. */
	@Transactional
	public StaffResponse addStaff(UUID ownerId, UUID shopId, StaffRequest request) {
		checkOwnShop(ownerId, shopId);
		User user = findExisting(request);
		if (user == null) {
			user = userRepository.getReferenceById(adminUserService.create(asStaff(shopId, request)).getId());
		}
		else {
			if (user.hasRole(RoleName.ADMIN)) {
				throw new ApiException(HttpStatus.CONFLICT, "This person cannot be added as staff");
			}
			if (user.getShop() != null) {
				throw new ApiException(HttpStatus.CONFLICT, "This person is already staff of a shop");
			}
			user.addRole(roleRepository.findByName(RoleName.STAFF).orElseThrow());
			user.setShop(shopRepository.getReferenceById(shopId));
			if (user.getFullName() == null) {
				user.setFullName(request.getFullName().trim());
			}
		}
		return StaffResponse.from(user);
	}

	/**
	 * Only for accounts that are nothing but staff. Whoever controls the email or number controls the
	 * account, so changing them could take over someone's customer or owner account.
	 */
	@Transactional
	public StaffResponse updateStaff(UUID ownerId, UUID shopId, UUID staffId, StaffRequest request) {
		User staff = findOwnStaff(ownerId, shopId, staffId);
		if (staff.getRoles().size() > 1) {
			throw new ApiException(HttpStatus.CONFLICT,
					"This person also uses the app in another role, so you cannot change their details");
		}
		adminUserService.update(staffId, asStaff(shopId, request));
		return StaffResponse.from(staff);
	}

	/** Their account is deleted too, unless they also use the app in another role. */
	@Transactional
	public void deleteStaff(UUID ownerId, UUID shopId, UUID staffId) {
		User staff = findOwnStaff(ownerId, shopId, staffId);
		staff.removeRole(RoleName.STAFF);
		staff.setShop(null);
		if (staff.getRoles().isEmpty()) {
			staff.markDeleted();
		}
	}

	/** Not in one transaction, because that would hold a database connection during the whole upload. */
	public ShopImageResponse addImage(UUID ownerId, UUID shopId, MultipartFile file) {
		checkOwnShop(ownerId, shopId);
		if (shopImageRepository.countByShopIdAndStatusNot(shopId, RecordStatus.DELETED) >= MAX_IMAGES) {
			throw new ApiException(HttpStatus.CONFLICT,
					"A shop can have up to %d images. Delete one first".formatted(MAX_IMAGES));
		}
		return adminShopService.addImage(shopId, imageStorageService.upload(file, "booksaloon/shops/" + shopId));
	}

	@Transactional
	public void reorderImages(UUID ownerId, UUID shopId, List<UUID> imageIds) {
		checkOwnShop(ownerId, shopId);
		adminShopService.reorderImages(shopId, imageIds);
	}

	@Transactional
	public void deleteImage(UUID ownerId, UUID shopId, UUID imageId) {
		checkOwnShop(ownerId, shopId);
		adminShopService.deleteImage(shopId, imageId);
	}

	/** Answers "not found" for other owners' shops too, so nobody can find out which ids exist. */
	private void checkOwnShop(UUID ownerId, UUID shopId) {
		if (!shopRepository.existsByIdAndOwnerIdAndStatusNot(shopId, ownerId, ShopStatus.DELETED)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Shop not found");
		}
	}

	private User findOwnStaff(UUID ownerId, UUID shopId, UUID staffId) {
		checkOwnShop(ownerId, shopId);
		return userRepository.findByIdAndShopIdAndStatusNot(staffId, shopId, UserStatus.DELETED)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Staff member not found"));
	}

	/** The user who already has this email or mobile number, or null. */
	private User findExisting(StaffRequest request) {
		Set<User> found = new HashSet<>();
		if (StringUtils.hasText(request.getEmail())) {
			userRepository.findByEmailIgnoreCaseAndStatusNot(request.getEmail().trim(), UserStatus.DELETED)
					.ifPresent(found::add);
		}
		if (request.getMobileNumber() != null) {
			found.addAll(userRepository.findByMobileNumberAndStatusNot(request.getMobileNumber(), UserStatus.DELETED));
		}
		if (found.size() > 1) {
			throw new ApiException(HttpStatus.CONFLICT, "This email and mobile number belong to different users");
		}
		return found.stream().findFirst().orElse(null);
	}

	/** Owners cannot give a shop to someone else, or make it a branch of someone else's shop. */
	private ShopRequest forOwner(UUID ownerId, ShopRequest request) {
		if (request.getParentShopId() != null) {
			checkOwnShop(ownerId, request.getParentShopId());
		}
		request.setOwnerId(ownerId);
		return request;
	}

	private static UserRequest asStaff(UUID shopId, StaffRequest request) {
		UserRequest user = new UserRequest();
		user.setFullName(request.getFullName());
		user.setEmail(request.getEmail());
		user.setMobileNumber(request.getMobileNumber());
		user.setRoles(Set.of(RoleName.STAFF));
		user.setShopId(shopId);
		return user;
	}

}
