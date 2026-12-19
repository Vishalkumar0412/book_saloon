package net.booksaloon.onboarding_service.util;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

import java.util.List;

public final class SearchUtil {

	private SearchUtil() {
	}

	/** True when any of the fields contains the text, ignoring case. */
	public static Predicate anyContains(CriteriaBuilder cb, String text, List<Expression<String>> fields) {
		// % and _ are wildcards in LIKE, so escape them to search for the characters themselves.
		String escaped = text.trim().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		return cb.or(fields.stream()
				.map(field -> cb.like(cb.lower(field), "%" + escaped + "%", '\\'))
				.toArray(Predicate[]::new));
	}

}
