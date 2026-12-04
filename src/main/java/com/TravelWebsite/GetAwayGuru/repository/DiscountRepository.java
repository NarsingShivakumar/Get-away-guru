package com.TravelWebsite.GetAwayGuru.repository;
import com.TravelWebsite.GetAwayGuru.model.Discount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.*;
public interface DiscountRepository extends JpaRepository<Discount,Long> {
    Optional<Discount> findByCode(String code);
    boolean existsByCode(String code);
    boolean existsByCodeAndIdNot(String code,Long id);
    List<Discount> findAllByOrderByUpdatedAtDesc();
    @Query("select d from Discount d where d.active=true and (d.startsAt is null or d.startsAt<=:now) and (d.endsAt is null or d.endsAt>:now) and (d.usageLimit is null or d.usedCount<d.usageLimit) order by d.id")
    List<Discount> live(@Param("now") Instant now);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Discount d where d.code=:code")
    Optional<Discount> lockByCode(@Param("code") String code);
}
