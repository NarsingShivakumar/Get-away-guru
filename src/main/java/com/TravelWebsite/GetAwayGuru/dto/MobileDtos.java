package com.TravelWebsite.GetAwayGuru.dto;
import com.TravelWebsite.GetAwayGuru.model.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
/** Mobile configuration, themes and discount contracts (GET /api/v1/mobile/config, /api/v1/admin/**, /api/v1/offers). */
public final class MobileDtos {
    private MobileDtos() {}
    public static final String COLOR="#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})";
    public static final String SLUG="[a-z0-9-]{2,40}";
    public static final String CODE="[A-Za-z0-9]{3,32}";
    public static final Set<String> SECTION_TYPES=Set.of("hero_banner","category_chips","destination_grid","package_carousel","stay_carousel","offer_strip");
    public static final Set<String> TAB_SCREENS=Set.of("home","explore","wishlist","trips","profile");
    public static final Set<String> CTA_ACTIONS=Set.of("open_explore","open_packages","open_stays","open_package","open_stay","open_destination","open_offers");
    public static final Set<String> TITLE_KEYS=Set.of("home","explore","wishlist","bookings","profile");
    public static final Set<String> ICONS=Set.of("home","compass","heart","luggage","user","search","palmtree","mountain","users","tent","calendar","hotel","plane","sparkles","tag","gift","map-pin","star","sun","snowflake","waves","landmark","ticket","circle");

    // ---------- theme tokens (stored as JSON) ----------
    public record Spacing(@Min(0) @Max(64) int xs,@Min(0) @Max(64) int sm,@Min(0) @Max(64) int md,@Min(0) @Max(64) int lg,@Min(0) @Max(64) int xl) {}
    public record Radius(@Min(0) @Max(999) int sm,@Min(0) @Max(999) int md,@Min(0) @Max(999) int lg,@Min(0) @Max(999) int pill) {}
    public record Typography(@Min(9) @Max(48) int display,@Min(9) @Max(48) int title,@Min(9) @Max(48) int heading,@Min(9) @Max(48) int body,@Min(9) @Max(48) int caption) {}
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ThemeTokens(
        @NotBlank @Pattern(regexp=COLOR) String primary,@NotBlank @Pattern(regexp=COLOR) String secondary,@NotBlank @Pattern(regexp=COLOR) String accent,
        @NotBlank @Pattern(regexp=COLOR) String background,@NotBlank @Pattern(regexp=COLOR) String surface,@NotBlank @Pattern(regexp=COLOR) String textPrimary,
        @NotBlank @Pattern(regexp=COLOR) String textSecondary,@NotBlank @Pattern(regexp=COLOR) String error,@NotBlank @Pattern(regexp=COLOR) String success,
        @Pattern(regexp=COLOR) String onPrimary,@Pattern(regexp=COLOR) String border,@Pattern(regexp=COLOR) String surfaceAlt,@Pattern(regexp="light|dark") String mode,
        @NotNull @Valid Spacing spacing,@NotNull @Valid Radius radius,@NotNull @Valid Typography typography) {}

    // ---------- config payload (stored as JSON) ----------
    public record FeatureFlags(boolean stays,boolean packages,boolean wishlist,boolean offers,boolean search,boolean booking) {
        public Map<String,Boolean> asMap(){Map<String,Boolean> m=new LinkedHashMap<>();m.put("stays",stays);m.put("packages",packages);m.put("wishlist",wishlist);m.put("offers",offers);m.put("search",search);m.put("booking",booking);return m;}
        public static FeatureFlags of(Map<String,Boolean> m){return new FeatureFlags(m.getOrDefault("stays",true),m.getOrDefault("packages",true),m.getOrDefault("wishlist",true),m.getOrDefault("offers",true),m.getOrDefault("search",true),m.getOrDefault("booking",true));}
    }
    public record Tab(String id,String label,String icon,String screen,boolean enabled,int order) {}
    @JsonInclude(JsonInclude.Include.NON_NULL) public record Background(String kind,String value) {}
    @JsonInclude(JsonInclude.Include.NON_NULL) public record Cta(String label,String action,String targetId) {}
    @JsonInclude(JsonInclude.Include.NON_NULL) public record Item(String id,String title,String subtitle,String label,String icon,String imageUrl,BigDecimal price,String code,String query,String targetId) {}
    @JsonInclude(JsonInclude.Include.NON_NULL) public record Section(String id,String type,boolean enabled,int order,String title,String subtitle,Background background,Cta cta,List<Item> items) {}
    public record DraftPayload(FeatureFlags flags,Map<String,String> titles,List<Tab> tabs,List<Section> sections) {}
    /** Exactly what the app receives. Published versions are immutable snapshots. */
    public record MobileConfig(int version,int schemaVersion,String activeThemeId,String themeName,String motif,ThemeTokens theme,FeatureFlags flags,Map<String,String> titles,List<Tab> tabs,List<Section> sections,Instant publishedAt) {}

    // ---------- admin: themes ----------
    public record ThemeInput(@Pattern(regexp=SLUG) String id,@NotBlank @Size(max=60) String name,@NotBlank @Size(max=60) String homeTitle,@Size(max=120) String heroSubtitle,
        @NotNull MobileTheme.Motif motif,@Pattern(regexp=CODE) String offerCode,@NotNull @Valid ThemeTokens tokens,Instant startsAt,Instant endsAt) {}
    public record ThemeView(String id,String name,String homeTitle,String heroSubtitle,MobileTheme.Motif motif,String offerCode,ThemeTokens tokens,Instant startsAt,Instant endsAt,boolean scheduledNow,String updatedBy,Instant updatedAt,long version) {}

    // ---------- admin: draft & publications ----------
    public record SectionPatch(@NotBlank @Size(max=64) String id,Boolean enabled,@Min(0) @Max(1000) Integer order,@Size(max=120) String title,@Size(max=200) String subtitle) {}
    public record DraftInput(@Pattern(regexp=SLUG) String activeThemeId,Map<String,@Size(max=60) String> titles,Map<String,Boolean> flags,@Size(max=30) List<@Valid SectionPatch> sections) {}
    public record PublicationView(int version,String themeId,String themeName,boolean active,String publishedBy,Instant publishedAt) {}

    // ---------- discounts ----------
    public record DiscountInput(@Pattern(regexp=CODE) String code,@NotBlank @Size(max=80) String name,@Size(max=200) String description,@NotNull Discount.Occasion occasion,
        @NotNull Discount.Type type,@NotNull @DecimalMin("0.01") @DecimalMax("1000000.00") @Digits(integer=8,fraction=2) BigDecimal value,
        @DecimalMin("0.01") @Digits(integer=8,fraction=2) BigDecimal maxDiscount,@DecimalMin("0.00") @Digits(integer=8,fraction=2) BigDecimal minOrderAmount,
        @NotNull Discount.Scope scope,@Size(max=100) String scopeValue,Instant startsAt,Instant endsAt,@Min(1) Integer usageLimit,@Min(1) Integer perUserLimit,boolean active) {}
    public record DiscountView(Long id,String code,String name,String description,Discount.Occasion occasion,Discount.Type type,BigDecimal value,BigDecimal maxDiscount,BigDecimal minOrderAmount,
        Discount.Scope scope,String scopeValue,Instant startsAt,Instant endsAt,Integer usageLimit,Integer perUserLimit,int usedCount,boolean active,boolean automatic,String updatedBy,Instant updatedAt,long version) {}
    public record DiscountStatus(boolean active) {}
    /** Public, customer-facing view of a live offer. */
    public record OfferView(String code,String name,String description,Discount.Occasion occasion,String label,Discount.Type type,BigDecimal value,BigDecimal maxDiscount,BigDecimal minOrderAmount,Discount.Scope scope,String scopeValue,Instant endsAt,boolean automatic) {}
    public record PricePreviewInput(@NotNull @Positive Long packageId,@Min(1) @Max(10) int travellers,@Pattern(regexp=CODE) String couponCode) {}
    public record PriceLine(String label,BigDecimal amount) {}
    public record PriceBreakdown(Long packageId,BigDecimal unitPrice,BigDecimal saleUnitPrice,int travellers,BigDecimal subtotal,BigDecimal automaticDiscount,String automaticLabel,
        String couponCode,BigDecimal couponDiscount,BigDecimal total,String currency,List<PriceLine> lines) {}
}
