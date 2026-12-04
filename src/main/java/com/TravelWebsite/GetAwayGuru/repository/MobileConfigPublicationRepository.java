package com.TravelWebsite.GetAwayGuru.repository;
import com.TravelWebsite.GetAwayGuru.model.MobileConfigPublication;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
public interface MobileConfigPublicationRepository extends JpaRepository<MobileConfigPublication,Long> {
    Optional<MobileConfigPublication> findFirstByActiveTrue();
    Optional<MobileConfigPublication> findByConfigVersion(int version);
    Page<MobileConfigPublication> findAllByOrderByConfigVersionDesc(Pageable pageable);
    @Query("select coalesce(max(p.configVersion),0) from MobileConfigPublication p") int maxVersion();
    @Modifying(flushAutomatically=true,clearAutomatically=true)
    @Query("update MobileConfigPublication p set p.active=false where p.active=true") int deactivateAll();
}
