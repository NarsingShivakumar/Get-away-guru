package com.TravelWebsite.GetAwayGuru.repository;
import com.TravelWebsite.GetAwayGuru.model.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import java.util.Optional;
public interface BookingRepository extends JpaRepository<Booking,Long> {
    Optional<Booking> findByUserIdAndRequestId(Long userId,String requestId);
    Page<Booking> findByUserIdOrderByCreatedAtDescIdDesc(Long userId,Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id=:id and b.user.id=:userId")
    Optional<Booking> lockOwned(@Param("id") Long id,@Param("userId") Long userId);
}
