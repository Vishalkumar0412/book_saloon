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
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.UserStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@EntityListeners({ AuditingEntityListener.class, PreventRemovalListener.class })
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Null until the user first signs in with Google, e.g. staff added by a shop owner. */
	private String googleId;

	/** Null until given, e.g. after signing up with a mobile number. */
	@Column(length = 150)
	private String fullName;

	/** Also holds removed roles. Use getRoles, hasRole, addRole and removeRole. */
	@OneToMany(mappedBy = "user", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
	private List<UserRole> userRoles = new ArrayList<>();

	/** The shop this user works at as staff. Null for everyone else, including owners (see Shop.owner). */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "shop_id")
	private Shop shop;

	private String email;

	/** BCrypt hash. Only admins have one; everyone else logs in with Google or OTP. */
	@Column(length = 100)
	private String passwordHash;

	@Column(name = "is_email_verified", nullable = false)
	private boolean emailVerified;

	@Column(length = 20)
	private String mobileNumber;

	@Column(name = "is_mobile_verified", nullable = false)
	private boolean mobileVerified;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private UserStatus status = UserStatus.ACTIVE;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@LastModifiedDate
	@Column(nullable = false)
	private Instant updatedAt;

	private Instant deletedAt;

	public Set<RoleName> getRoles() {
		Set<RoleName> roles = EnumSet.noneOf(RoleName.class);
		for (UserRole userRole : userRoles) {
			if (userRole.getStatus() != RecordStatus.DELETED) {
				roles.add(userRole.getRole().getName());
			}
		}
		return roles;
	}

	public boolean hasRole(RoleName name) {
		return getRoles().contains(name);
	}

	public void addRole(Role role) {
		if (!hasRole(role.getName())) {
			UserRole userRole = new UserRole();
			userRole.setUser(this);
			userRole.setRole(role);
			userRoles.add(userRole);
		}
	}

	public void removeRole(RoleName name) {
		userRoles.stream().filter(userRole -> userRole.getStatus() != RecordStatus.DELETED
				&& userRole.getRole().getName() == name).forEach(UserRole::markDeleted);
	}

	/** Use this instead of removing the row. */
	public void markDeleted() {
		status = UserStatus.DELETED;
		deletedAt = Instant.now();
	}

}
