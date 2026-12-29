package com.rental_demo.appliance_rental_platform.respository;

import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;

public final class Specs {
    private Specs() {}

    /** Equality filter, skipped when value is null. Supports paths like "appliance.supplier.id". */
    public static <T> Specification<T> eq(String field, Object value) {
        return (root, query, cb) -> {
            if (value == null) return cb.conjunction();
            Path<?> path = root;
            for (String part : field.split("\\.")) path = path.get(part);
            return cb.equal(path, value);
        };
    }
}
