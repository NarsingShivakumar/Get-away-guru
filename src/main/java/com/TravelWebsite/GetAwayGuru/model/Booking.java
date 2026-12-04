package com.TravelWebsite.GetAwayGuru.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
@Entity
@Table(name="travel_bookings",uniqueConstraints=@UniqueConstraint(columnNames={"user_id","request_id"}),indexes=@Index(name="idx_booking_user_date",columnList="user_id,created_at"))
public class Booking {
    public enum Status { PENDING_PAYMENT, CONFIRMED, PAYMENT_FAILED, CANCELLED }
    public enum PaymentMode { DEMO, RAZORPAY_TEST }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) public User user;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="package_id",nullable=false) public HolidayPackage holidayPackage;
    @Column(name="request_id",nullable=false,length=36) public String requestId;
    @Column(nullable=false,length=160) public String packageName;
    @Column(nullable=false,length=100) public String location;
    @Column(nullable=false,precision=12,scale=2) public BigDecimal unitPrice;
    @Column(nullable=false) public int travellers;
    @Column(nullable=false) public LocalDate travelDate;
    @Column(nullable=false,precision=14,scale=2) public BigDecimal totalAmount;
    @Column(nullable=false,length=3) public String currency="INR";
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) public Status status=Status.PENDING_PAYMENT;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) public PaymentMode paymentMode;
    @Column(unique=true,length=120) public String orderId;
    @Column(unique=true,length=120) public String paymentId;
    @Column(name="created_at",nullable=false) public Instant createdAt=Instant.now();
    public Instant paidAt;
    /** Pricing audit (nullable for bookings created before discounts existed). */
    @Column(precision=14,scale=2) public BigDecimal originalAmount;
    @Column(precision=14,scale=2) public BigDecimal discountAmount;
    @Column(length=32) public String couponCode;
    public Instant cancelledAt;
}
