package com.TravelWebsite.GetAwayGuru.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
/** One row per coupon use; enforces per-user limits and gives an audit trail. */
@Entity
@Table(name="discount_redemptions",uniqueConstraints=@UniqueConstraint(name="uk_redemption_booking",columnNames={"discount_id","booking_id"}),indexes=@Index(name="idx_redemption_user",columnList="discount_id,user_id"))
public class DiscountRedemption {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="discount_id",nullable=false) public Discount discount;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) public User user;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="booking_id",nullable=false) public Booking booking;
    @Column(nullable=false,precision=14,scale=2) public BigDecimal amount;
    @Column(nullable=false) public Instant createdAt=Instant.now();
    protected DiscountRedemption() {}
    public DiscountRedemption(Discount discount,User user,Booking booking,BigDecimal amount){this.discount=discount;this.user=user;this.booking=booking;this.amount=amount;}
}
