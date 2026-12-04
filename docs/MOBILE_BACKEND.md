# Mobile themes, festive campaigns & discounts (backend)

Branch `feature/mobile-themes-discounts` (from `develop`). Same stack and patterns as the existing code: Java 17, Spring Boot 3.2.0, JPA, PostgreSQL, JWT. Schema changes are applied by `spring.jpa.hibernate.ddl-auto=update`, like the existing tables. All new columns on `travel_bookings` are nullable, so existing bookings keep working.

## What's new

| Area | Classes |
|---|---|
| Themes (named, versioned, schedulable) | `model/MobileTheme`, `repository/MobileThemeRepository` |
| Draft + immutable publications | `model/MobileConfigDraft`, `model/MobileConfigPublication`, `service/MobileConfigService` |
| Campaign scheduler (Diwali, Christmas…) | `service/CampaignScheduler` → `MobileConfigService.applySchedule` |
| Discounts (festive / anniversary / seasonal / flash) | `model/Discount`, `model/DiscountRedemption`, `service/DiscountService` |
| Server pricing | `service/PricingService` (used by package listings, the price preview and booking creation) |
| API | `controller/MobileController` (public), `controller/AdminMobileController` (ADMIN) |
| Errors | `controller/ApiProblem` adds a machine-readable `code` to the existing `ProblemDetail` responses |
| Seed | `service/MobileSeed`: 9 themes, 8 offers, draft and publication v1 (idempotent via `seed_imports`) |

### Seeded themes

| id | Name | Motif | Offer | Window (IST) |
|---|---|---|---|---|
| `default` | Default · Explore | none | GETAWAY10 | – |
| `summer` | Summer · Beach escape | sun | GETAWAY10 | – |
| `festival` | Festival · Travel deals | sparkles | GETAWAY10 | – |
| `diwali` | Diwali · Festival of Lights | **fireworks** (crackers) | DIWALI20 | 22 Oct – 3 Nov 2027 |
| `christmas` | Christmas · Winter wonderland | snowfall | XMAS2500 | 15 Dec – 31 Dec 2026, 18:00 |
| `new-year` | New Year · Countdown | **fireworks** | NEWYEAR15 | 31 Dec 2026, 18:00 – 3 Jan 2027 |
| `holi` | Holi · Festival of Colours | colours | HOLI15 | 19 – 25 Mar 2027 |
| `anniversary` | Anniversary · Thank you sale | confetti | ANNIV12 (inactive until switched on) | manual |
| `dark` | Night · Dark mode | none | GETAWAY10 | – |

`motif` is an allowlist: `none, sparkles, diya, fireworks, snowfall, confetti, colours, sun, rain`. The app draws the matching animation; the backend never sends code.

## Endpoints

Public:
- `GET /api/v1/mobile/config?locale=en` returns the active snapshot with `ETag: "cfg-<version>"`. Sending a matching `If-None-Match` returns `304`. The response includes `themeName` and `motif`.
- `GET /api/v1/offers` lists live coupons and automatic sales.
- `POST /api/v1/offers/preview` takes `{packageId, travellers, couponCode?}` and returns the exact server breakdown. An optional bearer token enables per-user limits.

ADMIN (`401` when anonymous, `403` for `USER`; every write records the admin's username):
- Themes: `GET`/`POST /api/v1/admin/mobile/themes`, `PUT`/`DELETE /api/v1/admin/mobile/themes/{id}`. Names are unique and can be renamed freely. `DELETE` archives the theme and returns `409 THEME_IN_USE` while it is live, in the draft, or is the default.
- Draft: `GET`/`PUT /api/v1/admin/mobile/config`. When the theme changes, the home title follows the theme unless one is given. Flags, titles and section enable/order/title can also be patched.
- `POST /api/v1/admin/mobile/publish` is atomic: it locks the draft row, renders and validates the snapshot, deactivates the old publication and inserts version `n+1`.
- `GET /api/v1/admin/mobile/publications` lists history. `POST /api/v1/admin/mobile/publications/{v}/rollback` republishes old version `v` as a new version.
- `POST /api/v1/admin/mobile/schedule/run` runs the campaign scheduler immediately.
- Discounts: `GET`/`POST /api/v1/admin/discounts`, `GET`/`PUT /api/v1/admin/discounts/{id}`, `PATCH /api/v1/admin/discounts/{id}/status`.

Existing routes extended:
- `GET /GetAwayGuru/packages[/{id}]` now also returns `salePrice` and `discountLabel` while an automatic sale applies. `price` stays the list price, and the admin views never show a sale price.
- `POST /GetAwayGuru/bookings` accepts an optional `couponCode` and prices the booking on the server. The coupon row is locked so usage limits hold under concurrency. The response adds `originalAmount`, `discountAmount` and `couponCode`. When the `booking` flag is off it returns `403 FEATURE_DISABLED`.

### Pricing rules

1. The single best automatic sale for the package is applied per traveller.
2. Then the coupon is applied to that sale subtotal: `PERCENT` (capped by `maxDiscount`, at most 90%) or `FLAT`.
3. The coupon is checked for: active, inside its window, `usageLimit`, `perUserLimit`, scope (`ALL`, `CATEGORY`, `LOCATION` or `PACKAGE`) and `minOrderAmount`. Any failure returns `400 INVALID_COUPON` with a human-readable reason.
4. The total never drops below ₹1. All amounts round half-up to paise.

### Campaign scheduling

The scheduler runs every 60 s (`app.campaign.check-ms`). When a theme's window opens, it publishes that theme, unless an admin published manually after the window opened; the admin's choice wins. When a campaign the scheduler started ends, it reverts to `app.campaign.default-theme`. Overlapping windows resolve to the one that started most recently (Christmas → New Year).

## Catalogue search, cancellation & simulated outcomes (used by the mobile app)

- `GET /GetAwayGuru/packages` also accepts `q` (searches name, location and description), `minPrice`, `maxPrice` and `sort` (`recommended | price_asc | price_desc | name_asc`).
- `PATCH /GetAwayGuru/bookings/{id}/cancel` cancels a confirmed booking until the day before travel. Otherwise it returns `409 NOT_CANCELLABLE`. `BookingView` now includes `cancellable` and `cancelledAt`.
- **Forced outcomes are set on the server, never in the app**, with `SIMULATE_BOOKING`:
  `none` (default) · `conflict` → `409 SOLD_OUT` on create · `payment-failed` → demo payment returns `PAYMENT_FAILED` · `server-error` → `503`. A warning is logged at startup whenever it is active.
- The seeded config has `stays: false` because there is no stay/room inventory on this branch yet. Category chips use `category:<name>` / `location:<name>` queries.

## Configuration

| Property | Env | Default |
|---|---|---|
| `app.mobile.seed.enabled` | `MOBILE_SEED_ENABLED` | `true` |
| `app.mobile.seed.discounts` | `MOBILE_SEED_DISCOUNTS` | `true` |
| `app.campaign.scheduler-enabled` | `CAMPAIGN_SCHEDULER_ENABLED` | `true` |
| `app.campaign.check-ms` | `CAMPAIGN_CHECK_MS` | `60000` |
| `app.campaign.default-theme` | `CAMPAIGN_DEFAULT_THEME` | `default` |
| `app.simulation.booking` | `SIMULATE_BOOKING` | `none` |

## Tests and tools

- `MobileThemesDiscountsTest` covers: the seeded festive themes, ETag/304, admin permissions, theme create/rename/duplicate/invalid colour, draft vs live, single active publication, rollback, scheduler activate/revert, anniversary coupon + automatic sale pricing, usage limits, and server-side enforcement of the booking flag.
- Postman: `docs/GetAwayGuru-mobile.postman_collection.json`.
