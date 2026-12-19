package net.booksaloon.onboarding_service.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.dto.responseDto.AuditLogResponse;
import net.booksaloon.onboarding_service.dto.responseDto.DashboardResponse;
import net.booksaloon.onboarding_service.dto.responseDto.MigrationResponse;
import net.booksaloon.onboarding_service.dto.responseDto.PageResponse;
import net.booksaloon.onboarding_service.dto.responseDto.ReferenceResponse;
import net.booksaloon.onboarding_service.entity.AuditLog;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.AuditAction;
import net.booksaloon.onboarding_service.enums.RoleName;
import net.booksaloon.onboarding_service.enums.ShopStatus;
import net.booksaloon.onboarding_service.enums.UserStatus;
import net.booksaloon.onboarding_service.repository.AuditLogRepository;
import net.booksaloon.onboarding_service.repository.ShopRepository;
import net.booksaloon.onboarding_service.repository.UserRepository;
import org.flywaydb.core.Flyway;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** The read-only admin pages: dashboard, audit log and database migrations. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminReportService {

	private final UserRepository userRepository;
	private final ShopRepository shopRepository;
	private final AuditLogRepository auditLogRepository;
	private final Flyway flyway;

	public DashboardResponse dashboard() {
		Map<ShopStatus, Long> shops = new EnumMap<>(ShopStatus.class);
		for (ShopStatus status : ShopStatus.values()) {
			if (status != ShopStatus.DELETED) {
				shops.put(status, shopRepository.countByStatus(status));
			}
		}
		Map<RoleName, Long> users = new EnumMap<>(RoleName.class);
		for (RoleName role : RoleName.values()) {
			users.put(role, userRepository.countByRoleNameAndStatusNot(role, UserStatus.DELETED));
		}
		return new DashboardResponse(shops, users, userRepository.countByStatus(UserStatus.SUSPENDED));
	}

	/** Flyway opens its own connections, so this must not hold one in a transaction meanwhile. */
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public List<MigrationResponse> migrations() {
		return Arrays.stream(flyway.info().all()).map(MigrationResponse::from).toList();
	}

	public PageResponse<AuditLogResponse> auditLogs(String entityType, UUID entityId, AuditAction action,
			Pageable pageable) {
		Page<AuditLog> logs = auditLogRepository.findAll((root, query, cb) -> {
			List<Predicate> where = new ArrayList<>();
			if (entityType != null) {
				where.add(cb.equal(root.get("entityType"), entityType));
			}
			if (entityId != null) {
				where.add(cb.equal(root.get("entityId"), entityId));
			}
			if (action != null) {
				where.add(cb.equal(root.get("action"), action));
			}
			return cb.and(where.toArray(Predicate[]::new));
		}, pageable);

		// The actor is a user id, or a word such as SYSTEM when nobody was logged in.
		List<UUID> actorIds = logs.stream().map(AuditLog::getActor).distinct()
				.filter(actor -> actor.length() == 36).map(UUID::fromString).toList();
		Map<String, String> names = userRepository.findAllById(actorIds).stream()
				.collect(Collectors.toMap((User user) -> user.getId().toString(),
						user -> ReferenceResponse.from(user).getName()));
		return PageResponse.from(logs,
				log -> AuditLogResponse.from(log, names.getOrDefault(log.getActor(), log.getActor())));
	}

}
