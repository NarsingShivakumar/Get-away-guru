package com.TravelWebsite.GetAwayGuru.repository;
import com.TravelWebsite.GetAwayGuru.model.MobileTheme;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MobileThemeRepository extends JpaRepository<MobileTheme,String> {
    List<MobileTheme> findByArchivedFalseOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name,String id);
}
