package net.booksaloon.onboarding_service.repository;

import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

	@Override
	@EntityGraph(attributePaths = "shop")
	Page<User> findAll(Specification<User> specification, Pageable pageable);

	@EntityGraph(attributePaths = "userRoles.role")
	List<User> findByShopIdAndStatusNotOrderByCreatedAt(UUID shopId, UserStatus status);

	Optional<User> findByIdAndShopIdAndStatusNot(UUID id, UUID shopId, UserStatus status);

	long countByStatus(UserStatus status);

	/** Someone with two roles is counted once for each. */
	@Query("""
			select count(u) from UserRole userRole join userRole.user u
			where userRole.role.name = :role and userRole.status <> DELETED and u.status <> DELETED""")
	long countWithRole(RoleName role);

	List<User> findByMobileNumberAndStatusNot(String mobileNumber, UserStatus status);

	/** Pass a null id for a user who is not saved yet. */
	@Query("""
			select count(u) > 0 from User u
			where u.mobileNumber = :mobileNumber and u.status <> :deleted and (:id is null or u.id <> :id)""")
	boolean existsOtherWithMobileNumber(String mobileNumber, UUID id, UserStatus deleted);

	@EntityGraph(attributePaths = "userRoles.role")
	Optional<User> findWithRolesById(UUID id);

	@EntityGraph(attributePaths = "userRoles.role")
	Optional<User> findByGoogleIdAndStatusNot(String googleId, UserStatus status);

	@EntityGraph(attributePaths = "userRoles.role")
	Optional<User> findByEmailIgnoreCaseAndStatusNot(String email, UserStatus status);

	@EntityGraph(attributePaths = "userRoles.role")
	Optional<User> findByMobileNumberAndMobileVerifiedTrueAndStatusNot(String mobileNumber, UserStatus status);

	Optional<User> findFirstByMobileNumberAndMobileVerifiedFalseAndGoogleIdIsNullAndPasswordHashIsNullAndStatusNotOrderByCreatedAt(
			String mobileNumber, UserStatus status);

}
