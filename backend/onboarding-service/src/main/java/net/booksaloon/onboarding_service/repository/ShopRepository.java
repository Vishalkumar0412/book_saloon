package net.booksaloon.onboarding_service.repository;

import net.booksaloon.onboarding_service.entity.Shop;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShopRepository extends JpaRepository<Shop, UUID>, JpaSpecificationExecutor<Shop> {

	@Override
	@EntityGraph(attributePaths = { "owner", "address" })
	Page<Shop> findAll(Specification<Shop> specification, Pageable pageable);

	Optional<Shop> findByIdAndStatusNot(UUID id, ShopStatus status);

	@EntityGraph(attributePaths = { "owner", "address" })
	List<Shop> findByOwnerIdAndStatusNotOrderByCreatedAt(UUID ownerId, ShopStatus status);

	boolean existsByIdAndOwnerIdAndStatusNot(UUID id, UUID ownerId, ShopStatus status);

	boolean existsByOwnerAndStatusNot(User owner, ShopStatus status);

	boolean existsByParentShopAndStatusNot(Shop parentShop, ShopStatus status);

	long countByStatus(ShopStatus status);

}
