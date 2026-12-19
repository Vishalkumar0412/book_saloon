package net.booksaloon.onboarding_service.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.dto.requestDto.AddressRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopServiceRequest;
import net.booksaloon.onboarding_service.dto.requestDto.ShopTimingRequest;
import net.booksaloon.onboarding_service.dto.responseDto.PageResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopDetailResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopImageResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ShopSummaryResponse;
import net.booksaloon.onboarding_service.entity.Address;
import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.entity.ShopImage;
import net.booksaloon.onboarding_service.entity.ShopServiceEntity;
import net.booksaloon.onboarding_service.entity.ShopTiming;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.exception.ApiException;
import net.booksaloon.onboarding_service.repository.ShopImageRepository;
import net.booksaloon.onboarding_service.repository.ShopRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import net.booksaloon.onboarding_service.util.SearchUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminShopService {

	private final ShopRepository shopRepository;
	private final UserRepository userRepository;
	private final ShopImageRepository shopImageRepository;

	/** Deleted shops are listed only when asked for with status = DELETED. */
	@Transactional(readOnly = true)
	public PageResponse<ShopSummaryResponse> list(String search, ShopStatus status, ShopCategory category,
			Pageable pageable) {
		return PageResponse.from(shopRepository.findAll((root, query, cb) -> {
			List<Predicate> where = new ArrayList<>();
			where.add(status == null ? cb.notEqual(root.get("status"), ShopStatus.DELETED)
					: cb.equal(root.get("status"), status));
			if (category != null) {
				where.add(cb.equal(root.get("category"), category));
			}
			if (StringUtils.hasText(search)) {
				where.add(SearchUtil.anyContains(cb, search,
						List.of(root.get("name"), root.get("contactNumber"), root.get("address").get("city"))));
			}
			return cb.and(where.toArray(Predicate[]::new));
		}, pageable), ShopSummaryResponse::from);
	}

	/** Also returns a deleted shop, so admins can still look at it. */
	@Transactional(readOnly = true)
	public ShopDetailResponse get(UUID id) {
		return ShopDetailResponse.from(shopRepository.findById(id).orElseThrow(() -> notFound("Shop")));
	}

	/** A new shop starts as PENDING, like one registered by its owner. */
	@Transactional
	public ShopDetailResponse create(ShopRequest request) {
		Shop shop = new Shop();
		shop.setAddress(new Address());
		apply(shop, request);
		return ShopDetailResponse.from(shopRepository.save(shop));
	}

	@Transactional
	public ShopDetailResponse update(UUID id, ShopRequest request) {
		Shop shop = find(id);
		apply(shop, request);
		return ShopDetailResponse.from(shop);
	}

	/** ACTIVE approves a pending shop; INACTIVE rejects it or takes it offline. */
	@Transactional
	public void changeStatus(UUID id, ShopStatus status) {
		if (status == ShopStatus.DELETED) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Use delete to delete a shop");
		}
		Shop shop = find(id);
		shop.setStatus(status);
		if (status != ShopStatus.ACTIVE) {
			shop.setOpen(false);
		}
	}

	@Transactional
	public void changeOpen(UUID id, boolean open) {
		Shop shop = find(id);
		if (open && shop.getStatus() != ShopStatus.ACTIVE) {
			throw new ApiException(HttpStatus.CONFLICT, "Only an active shop can be opened");
		}
		shop.setOpen(open);
	}

	/** The staff keep their accounts but no longer belong to a shop. */
	@Transactional
	public void delete(UUID id) {
		Shop shop = find(id);
		if (shopRepository.existsByParentShopAndStatusNot(shop, ShopStatus.DELETED)) {
			throw new ApiException(HttpStatus.CONFLICT, "Delete the branches of this shop first");
		}
		shop.getStaff().forEach(user -> user.setShop(null));
		shop.setOpen(false);
		shop.markDeleted();
	}

	/** Days that are not in the list stay as they are. */
	@Transactional
	public void updateTimings(UUID id, List<ShopTimingRequest> requests) {
		Shop shop = find(id);
		for (ShopTimingRequest request : requests) {
			boolean closed = request.getIsClosed();
			if (!closed && (request.getOpensAt() == null || request.getClosesAt() == null
					|| request.getOpensAt().equals(request.getClosesAt()))) {
				throw new ApiException(HttpStatus.BAD_REQUEST,
						request.getDayOfWeek() + ": enter different opening and closing times, or mark it as closed");
			}
			ShopTiming timing = shop.getTimings().stream()
					.filter(existing -> existing.getDayOfWeek() == request.getDayOfWeek()).findFirst()
					.orElseGet(() -> {
						ShopTiming created = new ShopTiming();
						created.setShop(shop);
						created.setDayOfWeek(request.getDayOfWeek());
						shop.getTimings().add(created);
						return created;
					});
			timing.setClosed(closed);
			timing.setOpensAt(closed ? null : request.getOpensAt());
			timing.setClosesAt(closed ? null : request.getClosesAt());
		}
	}

	@Transactional
	public void addService(UUID shopId, ShopServiceRequest request) {
		Shop shop = find(shopId);
		ShopServiceEntity service = new ShopServiceEntity();
		service.setShop(shop);
		apply(service, request);
		shop.getServices().add(service);
	}

	@Transactional
	public void updateService(UUID shopId, UUID serviceId, ShopServiceRequest request) {
		apply(findService(shopId, serviceId), request);
	}

	@Transactional
	public void deleteService(UUID shopId, UUID serviceId) {
		findService(shopId, serviceId).markDeleted();
	}

	/** Puts the image last. Only for owners: admins must not add images. */
	@Transactional
	public ShopImageResponse addImage(UUID shopId, String imageUrl) {
		Shop shop = find(shopId);
		int lastOrder = shop.getImages().stream().filter(image -> image.getStatus() != RecordStatus.DELETED)
				.mapToInt(ShopImage::getDisplayOrder).max().orElse(-1);
		ShopImage image = new ShopImage();
		image.setShop(shop);
		image.setImageUrl(imageUrl);
		image.setDisplayOrder(lastOrder + 1);
		return ShopImageResponse.from(shopImageRepository.save(image));
	}

	@Transactional
	public void reorderImages(UUID shopId, List<UUID> imageIds) {
		List<ShopImage> images = find(shopId).getImages().stream()
				.filter(image -> image.getStatus() != RecordStatus.DELETED).toList();
		if (images.size() != imageIds.size()
				|| !images.stream().map(ShopImage::getId).collect(Collectors.toSet()).equals(new HashSet<>(imageIds))) {
			throw new ApiException(HttpStatus.CONFLICT, "The images have changed. Reload the page and try again");
		}
		images.forEach(image -> image.setDisplayOrder(imageIds.indexOf(image.getId())));
	}

	@Transactional
	public void deleteImage(UUID shopId, UUID imageId) {
		find(shopId).getImages().stream()
				.filter(image -> image.getId().equals(imageId) && image.getStatus() != RecordStatus.DELETED)
				.findFirst().orElseThrow(() -> notFound("Image"))
				.markDeleted();
	}

	private Shop find(UUID id) {
		return shopRepository.findByIdAndStatusNot(id, ShopStatus.DELETED).orElseThrow(() -> notFound("Shop"));
	}

	private ShopServiceEntity findService(UUID shopId, UUID serviceId) {
		return find(shopId).getServices().stream()
				.filter(service -> service.getId().equals(serviceId) && service.getStatus() != RecordStatus.DELETED)
				.findFirst().orElseThrow(() -> notFound("Service"));
	}

	private void apply(Shop shop, ShopRequest request) {
		// Look everything up before changing the shop: a query would save a half-changed one.
		if (request.getOwnerId() == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Choose an owner");
		}
		User owner = userRepository.findWithRolesById(request.getOwnerId())
				.filter(user -> user.getStatus() != UserStatus.DELETED
						&& user.hasRole(RoleName.SHOP_OWNER))
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "The owner must be a shop owner user"));
		Shop parentShop = request.getParentShopId() == null ? null : findParentShop(shop, request.getParentShopId());

		shop.setOwner(owner);
		shop.setParentShop(parentShop);
		shop.setName(request.getName().trim());
		shop.setDescription(textOrNull(request.getDescription()));
		shop.setEmail(textOrNull(request.getEmail()));
		shop.setContactNumber(request.getContactNumber());
		shop.setCategory(request.getCategory());
		shop.setShopType(request.getShopType());

		AddressRequest from = request.getAddress();
		Address address = shop.getAddress();
		address.setLine1(from.getLine1().trim());
		address.setLine2(textOrNull(from.getLine2()));
		address.setCity(from.getCity().trim());
		address.setState(from.getState().trim());
		address.setPostalCode(from.getPostalCode().trim());
		address.setCountry(from.getCountry().trim());
	}

	/** Branches go one level deep: a branch cannot have branches of its own. */
	private Shop findParentShop(Shop shop, UUID parentShopId) {
		Shop parent = shopRepository.findByIdAndStatusNot(parentShopId, ShopStatus.DELETED)
				.orElseThrow(() -> notFound("Main shop"));
		if (parent.getId().equals(shop.getId()) || parent.getParentShop() != null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "The main shop cannot be this shop or another branch");
		}
		if (shop.getId() != null && shopRepository.existsByParentShopAndStatusNot(shop, ShopStatus.DELETED)) {
			throw new ApiException(HttpStatus.CONFLICT, "This shop has branches, so it cannot become a branch");
		}
		return parent;
	}

	private static void apply(ShopServiceEntity service, ShopServiceRequest request) {
		if (request.getStatus() == RecordStatus.DELETED) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Use delete to delete a service");
		}
		service.setName(request.getName().trim());
		service.setDescription(textOrNull(request.getDescription()));
		service.setPrice(request.getPrice());
		service.setDurationMinutes(request.getDurationMinutes());
		service.setStatus(request.getStatus());
	}

	private static String textOrNull(String text) {
		return StringUtils.hasText(text) ? text.trim() : null;
	}

	private static ApiException notFound(String what) {
		return new ApiException(HttpStatus.NOT_FOUND, what + " not found");
	}

}
