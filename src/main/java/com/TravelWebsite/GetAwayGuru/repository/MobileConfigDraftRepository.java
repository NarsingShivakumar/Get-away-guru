package com.TravelWebsite.GetAwayGuru.repository;
import com.TravelWebsite.GetAwayGuru.model.MobileConfigDraft;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface MobileConfigDraftRepository extends JpaRepository<MobileConfigDraft,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from MobileConfigDraft d where d.id=:id")
    Optional<MobileConfigDraft> lock(@Param("id") Long id);
}
