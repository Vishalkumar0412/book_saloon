package net.booksaloon.onboarding_service.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageUtil {

	private PageUtil() {
	}

	/** Sorts by id too, so rows created at the same moment never move between pages. */
	public static Pageable newestFirst(int page, int size) {
		return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
	}

}
