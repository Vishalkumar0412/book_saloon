package net.booksaloon.onboarding_service.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.ShopCategory;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.ShopType;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// No CascadeType.REMOVE or orphanRemoval here: rows are never deleted.
@Getter
@Setter
@Entity
@EntityListeners({ AuditingEntityListener.class, PreventRemovalListener.class })
@Table(name = "shops")
public class Shop {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(columnDefinition = "text")
	private String description;

	private String email;

	@Column(nullable = false, length = 20)
	private String contactNumber;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ShopCategory category;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ShopType shopType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ShopStatus status = ShopStatus.PENDING;

	/** Whether the shop is open right now. Switched by hand; separate from status and the weekly timings. */
	@Column(name = "is_open", nullable = false)
	private boolean open;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private User owner;

	@OneToOne(fetch = FetchType.LAZY, optional = false, cascade = { CascadeType.PERSIST, CascadeType.MERGE })
	@JoinColumn(name = "address_id", nullable = false)
	private Address address;

	/** Null for a main shop; set when this shop is a branch. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "parent_shop_id")
	private Shop parentShop;

	@OneToMany(mappedBy = "parentShop")
	private List<Shop> branches = new ArrayList<>();

	@OneToMany(mappedBy = "shop", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
	private List<ShopTiming> timings = new ArrayList<>();

	/** Read-only side: add or remove staff with User.setShop(). */
	@OneToMany(mappedBy = "shop")
	private List<User> staff = new ArrayList<>();

	@OneToMany(mappedBy = "shop", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
	@OrderBy("displayOrder")
	private List<ShopImage> images = new ArrayList<>();

	@OneToMany(mappedBy = "shop", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
	private List<ShopServiceEntity> services = new ArrayList<>();

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@LastModifiedDate
	@Column(nullable = false)
	private Instant updatedAt;

	private Instant deletedAt;

	/** Use this instead of removing the row. */
	public void markDeleted() {
		status = ShopStatus.DELETED;
		deletedAt = Instant.now();
	}

}
