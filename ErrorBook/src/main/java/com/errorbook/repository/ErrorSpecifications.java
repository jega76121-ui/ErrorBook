package com.errorbook.repository;

import com.errorbook.entity.ProgrammingError;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Builds the dynamic WHERE clause for search + language/category filters. */
public final class ErrorSpecifications {

    private ErrorSpecifications() {
    }

    public static Specification<ProgrammingError> filter(String query, Long languageId, Long categoryId) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("errorMessage")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("keywords")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("description")), pattern, '\\')));
            }
            if (languageId != null) {
                predicates.add(cb.equal(root.get("language").get("id"), languageId));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** Escapes LIKE wildcards so a search for "100%" or "a_b" matches literally. */
    public static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
