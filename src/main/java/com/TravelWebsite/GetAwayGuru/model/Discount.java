package com.TravelWebsite.GetAwayGuru.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
/**
 * A coupon (code set) or an automatic sale (code null). Scope narrows which packages qualify:
 * ALL, CATEGORY (scopeValue = affordable|luxury|coupleFriendly), LOCATION (scopeValue = location), PACKAGE (scopeValue = package id).
 */
@Entity
@Table(name="discounts",uniqueConstraints=@UniqueConstraint(name="uk_discount_code",columnNames="code"),indexes=@Index(name="idx_discount_active_window",columnList="active,starts_at,ends_at"))
public class Discount {
    public enum Type { PERCENT, FLAT }
    public enum Scope { ALL, CATEGORY, LOCATION, PACKAGE }
    /** Why the offer exists; drives the badge shown in the app. */
    public enum Occasion { GENERAL, FESTIVAL, ANNIVERSARY, SEASONAL, FLASH }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(length=32) public String code;
    @Column(nullable=false,length=80) public String name;
    @Column(length=200) public String description;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) public Occasion occasion=Occasion.GENERAL;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) public Type type;
    @Column(nullable=false,precision=12,scale=2) public BigDecimal value;
    @Column(precision=12,scale=2) public BigDecimal maxDiscount;
    @Column(precision=12,scale=2) public BigDecimal minOrderAmount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) public Scope scope=Scope.ALL;
    @Column(length=100) public String scopeValue;
    @Column(name="starts_at") public Instant startsAt;
    @Column(name="ends_at") public Instant endsAt;
    public Integer usageLimit;
    public Integer perUserLimit;
    @Column(nullable=false) public int usedCount;
    @Column(nullable=false) public boolean active=true;
    @Column(nullable=false,length=64) public String updatedBy;
    @Column(nullable=false) public Instant updatedAt=Instant.now();
    @Version public long version;
    public boolean automatic(){return code==null;}
    public boolean liveAt(Instant now){return active&&(startsAt==null||!now.isBefore(startsAt))&&(endsAt==null||now.isBefore(endsAt))&&(usageLimit==null||usedCount<usageLimit);}
    public boolean appliesTo(HolidayPackage p){return switch(scope){
        case ALL->true;
        case CATEGORY->p.category!=null&&p.category.name().equals(scopeValue);
        case LOCATION->p.location!=null&&p.location.equalsIgnoreCase(scopeValue);
        case PACKAGE->p.id!=null&&String.valueOf(p.id).equals(scopeValue);
    };}
}
