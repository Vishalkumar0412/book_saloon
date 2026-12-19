package net.booksaloon.onboarding_service.audit;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import net.booksaloon.onboarding_service.entity.AuditLog;
import net.booksaloon.onboarding_service.entity.OtpCode;
import net.booksaloon.onboarding_service.entity.RefreshToken;
import net.booksaloon.onboarding_service.entity.Role;
import net.booksaloon.onboarding_service.entity.UserRole;
import net.booksaloon.onboarding_service.enums.AuditAction;
import org.hibernate.StatelessSession;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostInsertEventListener;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.event.spi.PostUpdateEventListener;
import org.hibernate.persister.entity.EntityPersister;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Records every create, update and delete of an entity. The log is written in the same transaction
 * as the change, so either both are saved or neither is.
 */
@Component
@RequiredArgsConstructor
public class AuditLogListener implements PostInsertEventListener, PostUpdateEventListener {

	/** OTPs and tokens are left out: logins are logged by AuthService, and their hashes do not belong here. */
	private static final Set<Class<?>> IGNORED_ENTITIES = Set.of(AuditLog.class, OtpCode.class, RefreshToken.class);

	private static final Set<String> IGNORED_FIELDS = Set.of("createdAt", "updatedAt", "passwordHash");

	private final EntityManagerFactory entityManagerFactory;

	@PostConstruct
	void register() {
		EventListenerRegistry registry = entityManagerFactory.unwrap(SessionFactoryImplementor.class)
				.getEventListenerRegistry();
		registry.appendListeners(EventType.POST_INSERT, this);
		registry.appendListeners(EventType.POST_UPDATE, this);
	}

	@Override
	public void onPostInsert(PostInsertEvent event) {
		if (IGNORED_ENTITIES.contains(event.getEntity().getClass())) {
			return;
		}
		Map<String, Object> changes = readableState(event.getPersister(), event.getState());
		changes.values().removeIf(Objects::isNull);
		save(event.getSession(), AuditAction.CREATED, event.getEntity(), event.getId(), changes);
	}

	@Override
	public void onPostUpdate(PostUpdateEvent event) {
		if (IGNORED_ENTITIES.contains(event.getEntity().getClass())) {
			return;
		}
		// The old state is null only for detached entities re-attached without loading them first.
		Map<String, Object> oldState = event.getOldState() == null ? Map.of()
				: readableState(event.getPersister(), event.getOldState());

		Map<String, Object> changes = new LinkedHashMap<>();
		readableState(event.getPersister(), event.getState()).forEach((field, newValue) -> {
			Object oldValue = oldState.get(field);
			if (!Objects.equals(oldValue, newValue)) {
				Map<String, Object> change = new LinkedHashMap<>();
				change.put("old", oldValue);
				change.put("new", newValue);
				changes.put(field, change);
			}
		});
		if (changes.isEmpty()) {
			return;
		}
		// Deleting only marks the row, so it arrives here as an update that fills deletedAt.
		boolean deleted = changes.get("deletedAt") instanceof Map<?, ?> change && change.get("new") != null;
		save(event.getSession(), deleted ? AuditAction.DELETED : AuditAction.UPDATED, event.getEntity(), event.getId(),
				changes);
	}

	@Override
	public boolean requiresPostCommitHandling(EntityPersister persister) {
		return false;
	}

	private static void save(SharedSessionContractImplementor session, AuditAction action, Object entity, Object id,
			Map<String, Object> changes) {
		// Role changes are logged under the user's id, so that they show up in the user's history.
		Object entityId = entity instanceof UserRole userRole ? userRole.getUser().getId() : id;
		AuditLog log = new AuditLog(currentActor(), action, entity.getClass().getSimpleName(), (UUID) entityId, changes);
		// The current session is busy flushing, so write through a separate one on the same connection.
		session.doWork(connection -> {
			try (StatelessSession auditSession = session.getFactory().withStatelessOptions()
					.connection(connection)
					.openStatelessSession()) {
				auditSession.insert(log);
			}
		});
	}

	private static String currentActor() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication == null ? "SYSTEM" : authentication.getName();
	}

	/** Field names with values simple enough to store as JSON; roles become their name, other entities their id. */
	private Map<String, Object> readableState(EntityPersister persister, Object[] state) {
		Map<String, Object> result = new LinkedHashMap<>();
		String[] names = persister.getPropertyNames();
		for (int i = 0; i < names.length; i++) {
			var type = persister.getPropertyTypes()[i];
			if (IGNORED_FIELDS.contains(names[i]) || type.isCollectionType()) {
				continue;
			}
			Object value = state[i];
			if (value instanceof Role role) {
				value = role.getName();
			}
			else if (value != null && type.isEntityType()) {
				value = entityManagerFactory.getPersistenceUnitUtil().getIdentifier(value);
			}
			result.put(names[i], readable(value));
		}
		return result;
	}

	private static Object readable(Object value) {
		return switch (value) {
			case null -> null;
			case Boolean bool -> bool;
			case Integer number -> number;
			case BigDecimal number -> number.stripTrailingZeros().toPlainString();
			default -> value.toString();
		};
	}

}
