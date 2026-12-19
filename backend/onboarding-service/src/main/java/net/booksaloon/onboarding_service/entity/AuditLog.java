package net.booksaloon.onboarding_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.booksaloon.onboarding_service.enums.AuditAction;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** One activity: who did what to which record. Written by AuditLogListener and never changed. */
@Getter
@Entity
@Table(name = "audit_logs")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Name of the logged-in user, or SYSTEM when there is none. */
	@Column(nullable = false)
	private String actor;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AuditAction action;

	@Column(nullable = false, length = 100)
	private String entityType;

	@Column(nullable = false)
	private UUID entityId;

	/** CREATED: field to value. UPDATED and DELETED: field to its "old" and "new" value. */
	@JdbcTypeCode(SqlTypes.JSON)
	private Map<String, Object> changes;

	@Column(nullable = false)
	private Instant createdAt;

	public AuditLog(String actor, AuditAction action, String entityType, UUID entityId, Map<String, Object> changes) {
		this.actor = actor;
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.changes = changes;
		this.createdAt = Instant.now();
	}

}
