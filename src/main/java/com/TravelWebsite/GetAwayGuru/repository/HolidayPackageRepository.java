package com.TravelWebsite.GetAwayGuru.repository;

import com.TravelWebsite.GetAwayGuru.model.HolidayPackage;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public interface HolidayPackageRepository
        extends JpaRepository<HolidayPackage, Long>,
        JpaSpecificationExecutor<HolidayPackage> {

    interface DestinationRow {

        String getLocation();

        HolidayPackage.Region getRegion();

        Long getId();
    }

    @Query("""
        SELECT p.location AS location,
               p.region AS region,
               MIN(p.id) AS id
        FROM HolidayPackage p
        WHERE p.active = true
        GROUP BY p.location, p.region
        ORDER BY p.location
    """)
    List<DestinationRow> destinations();

    /** Backwards-compatible overload used by existing callers. */
    default Page<HolidayPackage> search(
            boolean admin,
            String location,
            HolidayPackage.Category category,
            Pageable pageable
    ) {
        return search(admin, location, category, null, null, null, null, pageable);
    }

    /**
     * Catalogue search for web and mobile. q matches name/location/description (case-insensitive);
     * minPrice/maxPrice filter the list price; sort = recommended | price_asc | price_desc | name_asc.
     */
    default Page<HolidayPackage> search(
            boolean admin,
            String location,
            HolidayPackage.Category category,
            String q,
            java.math.BigDecimal minPrice,
            java.math.BigDecimal maxPrice,
            String sort,
            Pageable pageable
    ) {

        Specification<HolidayPackage> specification =
                (root, query, cb) -> {

                    List<Predicate> predicates = new ArrayList<>();

                    // Customers can only see active packages.
                    // Admin can see active and archived packages.
                    if (!admin) {
                        predicates.add(
                                cb.isTrue(root.<Boolean>get("active"))
                        );
                    }

                    // Add location filter only when provided.
                    if (location != null && !location.isBlank()) {

                        predicates.add(
                                cb.equal(
                                        cb.lower(root.<String>get("location")),
                                        location.trim().toLowerCase(Locale.ROOT)
                                )
                        );
                    }

                    // Free-text search across name, location and description.
                    if (q != null && !q.isBlank()) {
                        String like = "%" + q.trim().toLowerCase(Locale.ROOT)
                                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                        predicates.add(cb.or(
                                cb.like(cb.lower(root.<String>get("name")), like, '\\'),
                                cb.like(cb.lower(root.<String>get("location")), like, '\\'),
                                cb.like(cb.lower(root.<String>get("description")), like, '\\')
                        ));
                    }

                    if (minPrice != null) {
                        predicates.add(cb.greaterThanOrEqualTo(root.<java.math.BigDecimal>get("price"), minPrice));
                    }
                    if (maxPrice != null) {
                        predicates.add(cb.lessThanOrEqualTo(root.<java.math.BigDecimal>get("price"), maxPrice));
                    }

                    // Add category filter only when provided.
                    if (category != null) {

                        predicates.add(
                                cb.equal(
                                        root.<HolidayPackage.Category>get("category"),
                                        category
                                )
                        );
                    }

                    return cb.and(
                            predicates.toArray(new Predicate[0])
                    );
                };

        Sort order = switch (sort == null ? "recommended" : sort) {
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.asc("id"));
            case "price_desc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.asc("id"));
            case "name_asc" -> Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));
            default -> Sort.by(Sort.Direction.ASC, "id");
        };

        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                order
        );

        return findAll(specification, sortedPageable);
    }

    Optional<HolidayPackage> findByIdAndActiveTrue(Long id);

    boolean existsBySeedKey(String key);

    Optional<HolidayPackage> findBySeedKey(String key);
}