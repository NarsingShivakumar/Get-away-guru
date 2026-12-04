package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import com.TravelWebsite.GetAwayGuru.model.*;
import com.TravelWebsite.GetAwayGuru.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
/**
 * Seeds themes (3 required + festive campaigns), offers, the draft and publication v1.
 * Idempotent through seed_imports, like the catalogue Bootstrap. Admin edits are never overwritten.
 */
@Component @Order(20)
public class MobileSeed implements ApplicationRunner {
 private static final Logger log=LoggerFactory.getLogger(MobileSeed.class);
 private static final String THEMES_ID="mobile-themes-v1", DISCOUNTS_ID="mobile-discounts-v1", CONFIG_ID="mobile-config-v1", BY="seed";
 private static final ZoneOffset IST=ZoneOffset.ofHoursMinutes(5,30);
 private final MobileThemeRepository themes; private final DiscountRepository discounts; private final MobileConfigDraftRepository drafts; private final SeedImportRepository imports; private final MobileConfigService config;
 @Value("${app.mobile.seed.enabled:true}") private boolean enabled;
 @Value("${app.mobile.seed.discounts:true}") private boolean seedDiscounts;
 public MobileSeed(MobileThemeRepository themes,DiscountRepository discounts,MobileConfigDraftRepository drafts,SeedImportRepository imports,MobileConfigService config){this.themes=themes;this.discounts=discounts;this.drafts=drafts;this.imports=imports;this.config=config;}

 private static Instant ist(String localDateTime){return OffsetDateTime.of(java.time.LocalDateTime.parse(localDateTime),IST).toInstant();}
 private static final Spacing SPACING=new Spacing(4,8,16,24,32);
 private static final Radius RADIUS=new Radius(10,16,24,999);
 private static final Typography TYPE=new Typography(30,22,17,15,12);
 private static ThemeTokens tokens(String primary,String secondary,String accent,String background,String surface,String surfaceAlt,String textPrimary,String textSecondary,String border,String onPrimary,String mode){
  return new ThemeTokens(primary,secondary,accent,background,surface,textPrimary,textSecondary,"#C62828","#15803D",onPrimary,border,surfaceAlt,mode,SPACING,RADIUS,TYPE);
 }
 private static MobileTheme theme(String id,String name,String homeTitle,String subtitle,MobileTheme.Motif motif,String offer,ThemeTokens tokens,Instant start,Instant end){
  MobileTheme t=new MobileTheme();t.id=id;t.name=name;t.homeTitle=homeTitle;t.heroSubtitle=subtitle;t.motif=motif;t.offerCode=offer;t.tokens=tokens;t.startsAt=start;t.endsAt=end;t.updatedBy=BY;return t;
 }

 @Override @Transactional(rollbackFor=Exception.class)
 public void run(ApplicationArguments args){
  if(!enabled)return;
  if(seedDiscounts&&!imports.existsById(DISCOUNTS_ID)){seedDiscounts();imports.save(new SeedImport(DISCOUNTS_ID));}
  if(!imports.existsById(THEMES_ID)){seedThemes();imports.save(new SeedImport(THEMES_ID));}
  if(!imports.existsById(CONFIG_ID)&&drafts.findById(MobileConfigDraft.ID).isEmpty()){seedConfig();imports.saveAndFlush(new SeedImport(CONFIG_ID));config.publish(BY);}
 }

 private void seedThemes(){
  List<MobileTheme> list=List.of(
   theme("default","Default · Explore","Find your next getaway","Handpicked stays and holidays across India",MobileTheme.Motif.none,"GETAWAY10",
    tokens("#0F766E","#0E7490","#F59E0B","#F3FAF9","#FFFFFF","#E3F4F1","#0B2A2E","#557074","#D5E8E5","#FFFFFF","light"),null,null),
   theme("summer","Summer · Beach escape","Summer starts here","Beach escapes and island hops",MobileTheme.Motif.sun,"GETAWAY10",
    tokens("#C2410C","#EA7A4B","#1B9AAA","#FFF8F0","#FFFFFF","#FCEBD9","#3A1F14","#7D5A4A","#F3DCC6","#FFFFFF","light"),null,null),
   theme("festival","Festival · Travel deals","Celebrate with a getaway","Festive deals on family holidays",MobileTheme.Motif.sparkles,"GETAWAY10",
    tokens("#6D28D9","#8B5CF6","#D4A017","#FAF7FF","#FFFFFF","#EFE7FD","#24123F","#66558A","#E4D9F8","#FFFFFF","light"),null,null),
   theme("diwali","Diwali · Festival of Lights","Light up your Diwali getaway","Diyas, sweets and family time — book your festive trip",MobileTheme.Motif.fireworks,"DIWALI20",
    tokens("#9A1B3C","#E8590C","#F2B705","#FFF8EC","#FFFFFF","#FDEBD0","#3B0A17","#7A4B3A","#F3D9B1","#FFFFFF","light"),ist("2027-10-22T00:00"),ist("2027-11-03T00:00")),
   theme("christmas","Christmas · Winter wonderland","Merry Christmas, wanderer","Snowy escapes and cosy stays for the holidays",MobileTheme.Motif.snowfall,"XMAS2500",
    tokens("#B3122E","#1E6B45","#E0B040","#F7FAF8","#FFFFFF","#E6F2EA","#14231B","#4F6358","#D5E5DA","#FFFFFF","light"),ist("2026-12-15T00:00"),ist("2026-12-31T18:00")),
   theme("new-year","New Year · Countdown","Ring in the New Year somewhere new","Countdown parties, beach nights and hill sunrises",MobileTheme.Motif.fireworks,"NEWYEAR15",
    tokens("#1E2A78","#5B3FD9","#F5C542","#F6F7FF","#FFFFFF","#E8EAFB","#0F1640","#4A5280","#DADDF3","#FFFFFF","light"),ist("2026-12-31T18:00"),ist("2027-01-03T00:00")),
   theme("holi","Holi · Festival of Colours","Splash into a colourful Holi trip","Bright colours, great food and long weekends",MobileTheme.Motif.colours,"HOLI15",
    tokens("#C2185B","#7B2FF7","#FFB400","#FFF7FB","#FFFFFF","#FBE4EF","#2D0B1E","#6E4A5E","#F2D3E2","#FFFFFF","light"),ist("2027-03-19T00:00"),ist("2027-03-25T00:00")),
   theme("anniversary","Anniversary · Thank you sale","Our anniversary, your getaway","Thank you for travelling with us — anniversary prices inside",MobileTheme.Motif.confetti,"ANNIV12",
    tokens("#0B6E4F","#128C7E","#FF7A59","#F2FBF8","#FFFFFF","#DDF2EA","#082A20","#4C6F65","#CBE7DC","#FFFFFF","light"),null,null),
   theme("dark","Night · Dark mode","Find your next getaway","Handpicked stays and holidays across India",MobileTheme.Motif.none,"GETAWAY10",
    tokens("#2DD4BF","#38BDF8","#FBBF24","#0B1416","#142226","#1C2F34","#ECF7F6","#9DB6B8","#25393E","#04201D","dark"),null,null)
  );
  int added=0;
  for(MobileTheme t:list){
   if(themes.existsById(t.id))continue;
   if(t.offerCode!=null&&discounts.findByCode(t.offerCode).isEmpty())t.offerCode=null; // discounts seeding disabled
   themes.save(t);added++;
  }
  themes.flush();log.info("Mobile themes seeded: {}",added);
 }

 private void seedDiscounts(){
  record D(String code,String name,String description,Discount.Occasion occasion,Discount.Type type,String value,String max,String min,Discount.Scope scope,String scopeValue,Instant start,Instant end,Integer limit,Integer perUser,boolean active){}
  List<D> list=List.of(
   new D("GETAWAY10","Welcome offer","10% off your first getaway (up to ₹2,000)",Discount.Occasion.GENERAL,Discount.Type.PERCENT,"10","2000","5000",Discount.Scope.ALL,null,null,null,null,1,true),
   new D("DIWALI20","Diwali dhamaka","20% off festive holidays (up to ₹5,000)",Discount.Occasion.FESTIVAL,Discount.Type.PERCENT,"20","5000","15000",Discount.Scope.ALL,null,ist("2027-10-22T00:00"),ist("2027-11-03T00:00"),2000,1,true),
   new D("XMAS2500","Christmas cheer","Flat ₹2,500 off holidays above ₹20,000",Discount.Occasion.FESTIVAL,Discount.Type.FLAT,"2500",null,"20000",Discount.Scope.ALL,null,ist("2026-12-15T00:00"),ist("2026-12-31T18:00"),500,1,true),
   new D("NEWYEAR15","New Year countdown","15% off New Year trips (up to ₹4,000)",Discount.Occasion.FESTIVAL,Discount.Type.PERCENT,"15","4000","10000",Discount.Scope.ALL,null,ist("2026-12-31T18:00"),ist("2027-01-03T00:00"),1000,1,true),
   new D("HOLI15","Holi hai!","15% off colourful Holi getaways (up to ₹3,000)",Discount.Occasion.FESTIVAL,Discount.Type.PERCENT,"15","3000","8000",Discount.Scope.ALL,null,ist("2027-03-19T00:00"),ist("2027-03-25T00:00"),1000,1,true),
   new D("ANNIV12","Anniversary thank-you","12% off every package (up to ₹3,000) — switch on for the anniversary",Discount.Occasion.ANNIVERSARY,Discount.Type.PERCENT,"12","3000","5000",Discount.Scope.ALL,null,null,null,null,1,false),
   new D(null,"Winter hills sale","10% off Himalayan holidays this winter",Discount.Occasion.SEASONAL,Discount.Type.PERCENT,"10","4000",null,Discount.Scope.LOCATION,"Kullu Manali",ist("2026-12-01T00:00"),ist("2027-03-01T00:00"),null,null,true),
   new D(null,"Luxury week","5% off all luxury holidays",Discount.Occasion.FLASH,Discount.Type.PERCENT,"5","5000",null,Discount.Scope.CATEGORY,"luxury",null,null,null,null,false)
  );
  for(D d:list){
   if(d.code()!=null&&discounts.existsByCode(d.code()))continue;
   Discount x=new Discount();x.code=d.code();x.name=d.name();x.description=d.description();x.occasion=d.occasion();x.type=d.type();x.value=new BigDecimal(d.value()).setScale(2);
   x.maxDiscount=d.max()==null?null:new BigDecimal(d.max()).setScale(2);x.minOrderAmount=d.min()==null?null:new BigDecimal(d.min()).setScale(2);
   x.scope=d.scope();x.scopeValue=d.scopeValue();x.startsAt=d.start();x.endsAt=d.end();x.usageLimit=d.limit();x.perUserLimit=d.perUser();x.active=d.active();x.updatedBy=BY;
   discounts.save(x);
  }
  discounts.flush();log.info("Discounts seeded: {}",list.size());
 }

 private void seedConfig(){
  List<Tab> tabs=List.of(new Tab("tab-home","Home","home","home",true,1),new Tab("tab-explore","Explore","compass","explore",true,2),
   new Tab("tab-wishlist","Saved","heart","wishlist",true,3),new Tab("tab-trips","Trips","luggage","trips",true,4),new Tab("tab-profile","Account","user","profile",true,5));
  // Chip query syntax understood by the app: "category:<Category>" or "location:<Location>" (else free text).
  List<Item> chips=List.of(new Item("budget",null,null,"Budget","tag",null,null,null,"category:affordable",null),new Item("luxury",null,null,"Luxury","sparkles",null,null,null,"category:luxury",null),
   new Item("couples",null,null,"Couples","heart",null,null,null,"category:coupleFriendly",null),new Item("goa",null,null,"Goa","palmtree",null,null,null,"location:Goa",null),
   new Item("kerala",null,null,"Kerala","waves",null,null,null,"location:Kerala",null),new Item("ladakh",null,null,"Ladakh","mountain",null,null,null,"location:Ladakh",null),
   new Item("kashmir",null,null,"Kashmir","snowflake",null,null,null,"location:Kashmir",null));
  Background none=new Background("none",null);
  List<Section> sections=List.of(
   new Section("hero-main","hero_banner",true,1,"Find your next getaway","Handpicked stays and holidays across India",new Background("gradient","#0F766E,#0E7490"),new Cta("Explore trips","open_explore",null),List.of()),
   new Section("chips-mood","category_chips",true,2,"Travel by mood",null,none,null,chips),
   new Section("offer-main","offer_strip",true,3,"Great deals on getaways",null,new Background("gradient","#F59E0B,#F97316"),new Cta("View offers","open_offers",null),List.of()),
   new Section("dest-grid","destination_grid",true,4,"Trending destinations","Where India is heading this season",none,null,List.of()),
   new Section("pkg-carousel","package_carousel",true,5,"Holiday packages","Stress-free itineraries",none,new Cta("See all","open_packages",null),List.of()),
   new Section("stay-carousel","stay_carousel",false,6,"Stays you will love","Verified hotels with free cancellation",none,new Cta("See all","open_stays",null),List.of()));
  Map<String,String> titles=new LinkedHashMap<>();titles.put("home","Find your next getaway");titles.put("explore","Discover");titles.put("wishlist","Saved");titles.put("bookings","My trips");titles.put("profile","Your account");
  MobileConfigDraft d=new MobileConfigDraft();d.activeThemeId="default";d.payload=new DraftPayload(new FeatureFlags(false,true,true,true,true,true),titles,tabs,sections); // stays off until stay/room inventory exists
  d.updatedBy=BY;
  drafts.saveAndFlush(d);
 }
}
