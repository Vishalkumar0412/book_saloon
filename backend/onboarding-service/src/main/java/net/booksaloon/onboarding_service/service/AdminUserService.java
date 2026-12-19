package net.booksaloon.onboarding_service.service;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.dto.requestDto.UserRequest;
import net.booksaloon.onboarding_service.dto.responseDto.AdminUserResponse;
import net.booksaloon.onboarding_service.dto.responseDto.PageResponse;
import net.booksaloon.onboarding_service.entity.Role;
import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.entity.UserRole;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.exception.ApiException;
import net.booksaloon.onboarding_service.repository.RoleRepository;
import net.booksaloon.onboarding_service.repository.ShopRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import net.booksaloon.onboarding_service.util.SearchUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Lets admins manage everyone except admins. Admin accounts are created and changed only in the
 * database, so a mistake here cannot create one or lock the last one out.
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final ShopRepository shopRepository;

	/** Deleted users are listed only when asked for with status = DELETED. */
	@Transactional(readOnly = true)
	public PageResponse<AdminUserResponse> list(String search, RoleName role, UserStatus status, Pageable pageable) {
		return PageResponse.from(userRepository.findAll((root, query, cb) -> {
			List<Predicate> where = new ArrayList<>();
			where.add(status == null ? cb.notEqual(root.get("status"), UserStatus.DELETED)
					: cb.equal(root.get("status"), status));
			if (role != null) {
				Subquery<Integer> hasRole = query.subquery(Integer.class);
				Root<UserRole> userRole = hasRole.from(UserRole.class);
				where.add(cb.exists(hasRole.select(cb.literal(1)).where(cb.equal(userRole.get("user"), root),
						cb.equal(userRole.get("role").get("name"), role),
						cb.notEqual(userRole.get("status"), RecordStatus.DELETED))));
			}
			if (StringUtils.hasText(search)) {
				where.add(SearchUtil.anyContains(cb, search,
						List.of(root.get("fullName"), root.get("email"), root.get("mobileNumber"))));
			}
			return cb.and(where.toArray(Predicate[]::new));
		}, pageable), AdminUserResponse::from);
	}

	@Transactional
	public AdminUserResponse create(UserRequest request) {
		User user = new User();
		apply(user, request);
		return AdminUserResponse.from(userRepository.save(user));
	}

	@Transactional
	public AdminUserResponse update(UUID id, UserRequest request) {
		User user = findEditable(id);
		if (!request.getRoles().contains(RoleName.SHOP_OWNER)) {
			checkOwnsNoShop(user);
		}
		apply(user, request);
		return AdminUserResponse.from(user);
	}

	@Transactional
	public void changeStatus(UUID id, UserStatus status) {
		if (status == UserStatus.DELETED) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Use delete to delete a user");
		}
		findEditable(id).setStatus(status);
	}

	@Transactional
	public void delete(UUID id) {
		User user = findEditable(id);
		checkOwnsNoShop(user);
		user.markDeleted();
	}

	private User findEditable(UUID id) {
		User user = userRepository.findWithRolesById(id)
				.filter(found -> found.getStatus() != UserStatus.DELETED)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
		if (user.hasRole(RoleName.ADMIN)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Admin accounts cannot be changed here");
		}
		return user;
	}

	private void checkOwnsNoShop(User user) {
		if (shopRepository.existsByOwnerAndStatusNot(user, ShopStatus.DELETED)) {
			throw new ApiException(HttpStatus.CONFLICT,
					"This user owns a shop. Give the shop another owner or delete it first");
		}
	}

	private void apply(User user, UserRequest request) {
		Set<RoleName> roles = request.getRoles();
		if (roles.contains(RoleName.ADMIN)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Admins cannot be created here");
		}
		String email = StringUtils.hasText(request.getEmail()) ? request.getEmail().trim() : null;
		String mobileNumber = request.getMobileNumber();
		if (email == null && mobileNumber == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Enter an email or a mobile number");
		}
		// Look everything up before changing the user: a query would save a half-changed one.
		checkNotTaken(user, email, mobileNumber);
		Shop shop = roles.contains(RoleName.STAFF) ? findShop(request.getShopId()) : null;
		List<Role> newRoles = roles.stream().map(name -> roleRepository.findByName(name).orElseThrow()).toList();

		// A new email or number has not been proven to belong to the user yet.
		user.setEmailVerified(user.isEmailVerified() && email != null && email.equalsIgnoreCase(user.getEmail()));
		user.setMobileVerified(user.isMobileVerified() && Objects.equals(mobileNumber, user.getMobileNumber()));
		user.getRoles().stream().filter(name -> !roles.contains(name)).forEach(user::removeRole);
		newRoles.forEach(user::addRole);
		user.setShop(shop);
		user.setFullName(request.getFullName().trim());
		user.setEmail(email);
		user.setMobileNumber(mobileNumber);
	}

	private void checkNotTaken(User user, String email, String mobileNumber) {
		if (email != null && userRepository.findByEmailIgnoreCaseAndStatusNot(email, UserStatus.DELETED)
				.filter(other -> !other.getId().equals(user.getId())).isPresent()) {
			throw new ApiException(HttpStatus.CONFLICT, "Another user already has this email");
		}
		if (mobileNumber != null && userRepository
				.existsOtherWithMobileNumber(mobileNumber, user.getId(), UserStatus.DELETED)) {
			throw new ApiException(HttpStatus.CONFLICT, "Another user already has this mobile number");
		}
	}

	private Shop findShop(UUID shopId) {
		if (shopId == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Choose the shop this staff member works at");
		}
		return shopRepository.findByIdAndStatusNot(shopId, ShopStatus.DELETED)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Shop not found"));
	}

}
