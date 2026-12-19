package net.booksaloon.onboarding_service.repository;

import net.booksaloon.onboarding_service.entity.Role;
import net.booksaloon.onboarding_service.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

	Optional<Role> findByName(RoleName name);

}
