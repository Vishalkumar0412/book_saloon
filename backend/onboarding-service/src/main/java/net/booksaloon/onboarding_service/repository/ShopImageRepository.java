package net.booksaloon.onboarding_service.repository;

import net.booksaloon.onboarding_service.entity.ShopImage;
import net.booksaloon.onboarding_service.enums.RecordStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ShopImageRepository extends JpaRepository<ShopImage, UUID> {

	long countByShopIdAndStatusNot(UUID shopId, RecordStatus status);

}
