package net.booksaloon.onboarding_service.audit;

import jakarta.persistence.EntityManager;
import net.booksaloon.onboarding_service.entity.AuditLog;
import net.booksaloon.onboarding_service.entity.Role;
import net.booksaloon.onboarding_service.entity.User;
import net.booksaloon.onboarding_service.enums.AuditAction;
import net.booksaloon.onboarding_service.enums.RoleName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AuditLogListenerTests {

	@Autowired
	private EntityManager em;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	@Transactional
	@WithMockUser("owner-1")
	void recordsCreateUpdateAndDelete() {
		User user = saveUser();
		em.clear();

		em.find(User.class, user.getId()).setFullName("New Name");
		em.flush();
		em.find(User.class, user.getId()).markDeleted();
		em.flush();

		List<AuditLog> logs = logsFor(user.getId(), "User");
		assertThat(logs).extracting(AuditLog::getAction)
				.containsExactly(AuditAction.CREATED, AuditAction.UPDATED, AuditAction.DELETED);
		assertThat(logs).allSatisfy(log -> {
			assertThat(log.getActor()).isEqualTo("owner-1");
			assertThat(log.getEntityType()).isEqualTo("User");
		});
		assertThat(logs.get(0).getChanges()).containsEntry("fullName", "Old Name")
				.containsEntry("emailVerified", false);
		assertThat(logs.get(1).getChanges())
				.isEqualTo(Map.of("fullName", Map.of("old", "Old Name", "new", "New Name")));
		assertThat(logs.get(2).getChanges()).containsEntry("status", Map.of("old", "ACTIVE", "new", "DELETED"));
	}

	@Test
	@Transactional
	void recordsRoleChangesInTheHistoryOfTheUser() {
		User user = saveUser();
		user.removeRole(RoleName.CUSTOMER);
		em.flush();

		List<AuditLog> logs = logsFor(user.getId(), "UserRole");
		assertThat(logs).extracting(AuditLog::getAction).containsExactly(AuditAction.CREATED, AuditAction.DELETED);
		assertThat(logs.getFirst().getChanges()).containsEntry("role", "CUSTOMER");
		assertThat(user.getRoles()).isEmpty();
	}

	@Test
	void rollbackAlsoRemovesTheLog() {
		TransactionTemplate transaction = new TransactionTemplate(transactionManager);
		UUID id = transaction.execute(status -> {
			User user = saveUser();
			assertThat(logsFor(user.getId(), "User")).hasSize(1).first().extracting(AuditLog::getActor).isEqualTo("SYSTEM");
			status.setRollbackOnly();
			return user.getId();
		});

		assertThat(logsFor(id, "User")).isEmpty();
	}

	private User saveUser() {
		User user = new User();
		user.setFullName("Old Name");
		user.setEmail(UUID.randomUUID() + "@example.com");
		user.addRole(em.createQuery("from Role where name = :name", Role.class)
				.setParameter("name", RoleName.CUSTOMER)
				.getSingleResult());
		em.persist(user);
		em.flush();
		return user;
	}

	private List<AuditLog> logsFor(UUID entityId, String entityType) {
		return em.createQuery("from AuditLog where entityId = :id and entityType = :type order by createdAt",
						AuditLog.class)
				.setParameter("id", entityId)
				.setParameter("type", entityType)
				.getResultList();
	}

}
