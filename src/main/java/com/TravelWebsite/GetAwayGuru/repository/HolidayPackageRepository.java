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

    default Page<HolidayPackage> search(
            boolean admin,
            String location,
            HolidayPackage.Category category,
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

        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.ASC, "id")
        );

        return findAll(specification, sortedPageable);
    }

    Optional<HolidayPackage> findByIdAndActiveTrue(Long id);

    boolean existsBySeedKey(String key);

    Optional<HolidayPackage> findBySeedKey(String key);
}