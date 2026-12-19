package net.booksaloon.onboarding_service.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Fills the @CreatedDate and @LastModifiedDate fields of entities. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
