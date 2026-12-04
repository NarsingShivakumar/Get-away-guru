package com.TravelWebsite.GetAwayGuru.model;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.ThemeTokens;
import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
/** A named, versioned mobile theme (e.g. Diwali, Christmas). Tokens are validated JSON (jsonb on PostgreSQL). */
@Entity
@Table(name="mobile_themes",uniqueConstraints=@UniqueConstraint(name="uk_mobile_theme_name",columnNames="name"),indexes=@Index(name="idx_mobile_theme_window",columnList="archived,starts_at,ends_at"))
public class MobileTheme {
    /** Decorative overlay the app may render on the hero; allowlisted on both sides. */
    public enum Motif { none, sparkles, diya, fireworks, snowfall, confetti, colours, sun, rain }
    @Id @Column(length=40) public String id;
    @Column(nullable=false,length=60) public String name;
    @Column(nullable=false,length=60) public String homeTitle;
    @Column(length=120) public String heroSubtitle;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) public Motif motif=Motif.none;
    /** Optional coupon promoted while this theme is live (offer strip). */
    @Column(length=32) public String offerCode;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable=false) public ThemeTokens tokens;
    /** Optional campaign window; the scheduler activates/reverts automatically. */
    @Column(name="starts_at") public Instant startsAt;
    @Column(name="ends_at") public Instant endsAt;
    @Column(nullable=false) public boolean archived;
    @Column(nullable=false,length=64) public String updatedBy;
    @Column(nullable=false) public Instant updatedAt=Instant.now();
    @Version public long version;
    public boolean scheduledAt(Instant now){return !archived&&startsAt!=null&&endsAt!=null&&!now.isBefore(startsAt)&&now.isBefore(endsAt);}
}
