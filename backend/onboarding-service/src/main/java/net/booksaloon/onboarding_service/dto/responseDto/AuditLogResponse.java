package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.booksaloon.onboarding_service.entity.AuditLog;
import net.booksaloon.onboarding_service.enums.AuditAction;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class AuditLogResponse {

	private final UUID id;

	/** The user's name, or SYSTEM or anonymousUser when nobody was logged in. */
	private final String actor;

	private final AuditAction action;

	private final String entityType;

	private final UUID entityId;

	private final Map<String, Object> changes;

	private final Instant createdAt;

	public static AuditLogResponse from(AuditLog log, String actorName) {
		return new AuditLogResponse(log.getId(), actorName, log.getAction(), log.getEntityType(), log.getEntityId(),
				log.getChanges(), log.getCreatedAt());
	}

}
