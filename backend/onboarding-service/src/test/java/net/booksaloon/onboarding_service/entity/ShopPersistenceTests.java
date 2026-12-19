package net.booksaloon.onboarding_service.entity;

import jakarta.persistence.EntityManager;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.ShopType;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import net.booksaloon.onboarding_service.enums.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Each test rolls back, so nothing is left in the database. */
@SpringBootTest
@Transactional
class ShopPersistenceTests {

	@Autowired
	private EntityManager em;

	@Test
	void savesShopWithAllItsParts() {
		Shop main = shop("Main", user(RoleName.SHOP_OWNER));
		Shop branch = shop("Branch", main.getOwner());
		branch.setParentShop(main);
		flushAndClear();

		Shop found = em.find(Shop.class, main.getId());
		assertThat(found.getStatus()).isEqualTo(ShopStatus.PENDING);
		assertThat(found.isOpen()).isFalse();
		found.setOpen(true);
		flushAndClear();
		found = em.find(Shop.class, main.getId());
		assertThat(found.isOpen()).isTrue();
		assertThat(found.getCreatedAt()).isNotNull();
		assertThat(found.getUpdatedAt()).isNotNull();
		assertThat(found.getAddress().getCity()).isEqualTo("Pune");
		assertThat(found.getTimings()).hasSize(1);
		assertThat(found.getStaff()).hasSize(1);
		assertThat(found.getImages()).hasSize(1);
		assertThat(found.getServices()).hasSize(1);
		assertThat(found.getBranches()).extracting(Shop::getId).containsExactly(branch.getId());
	}

	@Test
	void deletingOnlyMarksRowsAsDeleted() {
		Shop shop = shop("Main", user(RoleName.SHOP_OWNER));
		ShopImage image = shop.getImages().getFirst();
		ShopServiceEntity service = shop.getServices().getFirst();
		User user = shop.getStaff().getFirst();
		flushAndClear();

		em.find(ShopImage.class, image.getId()).markDeleted();
		em.find(ShopServiceEntity.class, service.getId()).markDeleted();
		em.find(Shop.class, shop.getId()).markDeleted();
		em.find(User.class, user.getId()).markDeleted();
		flushAndClear();

		assertThat(em.find(Shop.class, shop.getId()).getStatus()).isEqualTo(ShopStatus.DELETED);
		assertThat(em.find(Shop.class, shop.getId()).getDeletedAt()).isNotNull();
		assertThat(em.find(User.class, user.getId()).getStatus()).isEqualTo(UserStatus.DELETED);
		assertThat(em.find(User.class, user.getId()).getDeletedAt()).isNotNull();
		assertThat(em.find(ShopImage.class, image.getId()).getStatus()).isEqualTo(RecordStatus.DELETED);
		assertThat(em.find(ShopServiceEntity.class, service.getId()).getStatus()).isEqualTo(RecordStatus.DELETED);
	}

	@Test
	void deletedUserCanSignUpAgainWithSameEmailAndGoogleId() {
		User first = user(RoleName.CUSTOMER);
		flushAndClear();
		em.find(User.class, first.getId()).markDeleted();
		flushAndClear();

		User second = newUser(RoleName.CUSTOMER);
		second.setEmail(first.getEmail());
		second.setGoogleId(first.getGoogleId());
		em.persist(second);
		em.flush();

		assertThat(second.getId()).isNotEqualTo(first.getId());
	}

	@Test
	void realDeletesAreBlocked() {
		User user = user(RoleName.CUSTOMER);
		em.flush();

		assertThatThrownBy(() -> em.remove(user)).hasStackTraceContaining("never removed");
	}

	private User user(RoleName roleName) {
		User user = newUser(roleName);
		em.persist(user);
		return user;
	}

	private User newUser(RoleName roleName) {
		User user = new User();
		user.setFullName("Test User");
		user.setEmail(UUID.randomUUID() + "@example.com");
		user.setGoogleId(UUID.randomUUID().toString());
		user.setRole(em.createQuery("from Role where name = :name", Role.class)
				.setParameter("name", roleName)
				.getSingleResult());
		return user;
	}

	private Shop shop(String name, User owner) {
		Address address = new Address();
		address.setLine1("1 Test Road");
		address.setCity("Pune");
		address.setState("Maharashtra");
		address.setPostalCode("411001");
		address.setCountry("India");

		Shop shop = new Shop();
		shop.setName(name);
		shop.setContactNumber("0000000000");
		shop.setCategory(ShopCategory.SALON);
		shop.setShopType(ShopType.UNISEX);
		shop.setOwner(owner);
		shop.setAddress(address);

		ShopTiming timing = new ShopTiming();
		timing.setShop(shop);
		timing.setDayOfWeek(DayOfWeek.MONDAY);
		timing.setOpensAt(LocalTime.of(9, 0));
		timing.setClosesAt(LocalTime.of(20, 0));
		shop.getTimings().add(timing);

		ShopImage image = new ShopImage();
		image.setShop(shop);
		image.setImageUrl("https://example.com/shop.jpg");
		shop.getImages().add(image);

		ShopServiceEntity service = new ShopServiceEntity();
		service.setShop(shop);
		service.setName("Haircut");
		service.setPrice(new BigDecimal("250.00"));
		service.setDurationMinutes(30);
		shop.getServices().add(service);

		em.persist(shop);

		User staff = user(RoleName.STAFF);
		staff.setShop(shop);
		shop.getStaff().add(staff);
		return shop;
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

}
