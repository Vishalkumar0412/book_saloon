package net.booksaloon.onboarding_service.entity;

import jakarta.persistence.PreRemove;

/** Blocks real deletes, because rows are never removed from the database. */
public class PreventRemovalListener {

	@PreRemove
	void preventRemoval(Object entity) {
		throw new UnsupportedOperationException(
				entity.getClass().getSimpleName() + " rows are never removed from the database; mark them as deleted");
	}

}
