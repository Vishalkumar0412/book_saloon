package net.booksaloon.onboarding_service.dto.responseDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;

import java.time.Instant;

/** One Flyway migration file and what happened to it. */
@Getter
@AllArgsConstructor
public class MigrationResponse {

	/** Null for repeatable (R__) migrations. */
	private final String version;

	private final String description;

	private final String script;

	private final MigrationState state;

	/** This and the fields below are null until the migration has run. */
	private final Instant installedOn;

	private final String installedBy;

	private final Integer executionTimeMs;

	public static MigrationResponse from(MigrationInfo info) {
		return new MigrationResponse(info.getVersion() == null ? null : info.getVersion().getVersion(),
				info.getDescription(), info.getScript(), info.getState(),
				info.getInstalledOn() == null ? null : Instant.ofEpochMilli(info.getInstalledOn().getTime()),
				info.getInstalledBy(), info.getExecutionTime());
	}

}
