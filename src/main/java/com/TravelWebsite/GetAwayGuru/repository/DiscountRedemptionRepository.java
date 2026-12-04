package com.TravelWebsite.GetAwayGuru.repository;
import com.TravelWebsite.GetAwayGuru.model.DiscountRedemption;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DiscountRedemptionRepository extends JpaRepository<DiscountRedemption,Long> {
    long countByDiscountIdAndUserId(Long discountId,Long userId);
}
