package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.controller.ApiProblem;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import static com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import com.TravelWebsite.GetAwayGuru.model.*;
import com.TravelWebsite.GetAwayGuru.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
/**
 * Themes, the editable draft and immutable publications. Every publish locks the single draft row,
 * renders a full snapshot, deactivates the old publication and inserts the new one in one transaction.
 */
@Service
public class MobileConfigService {
 public static final int SCHEMA_VERSION=1;
 public static final String SCHEDULER="scheduler";
 private static final Logger log=LoggerFactory.getLogger(MobileConfigService.class);
 private final MobileThemeRepository themes; private final MobileConfigDraftRepository drafts; private final MobileConfigPublicationRepository publications; private final DiscountRepository discounts; private final String defaultTheme;
 public MobileConfigService(MobileThemeRepository themes,MobileConfigDraftRepository drafts,MobileConfigPublicationRepository publications,DiscountRepository discounts,@Value("${app.campaign.default-theme:default}") String defaultTheme){
  this.themes=themes;this.drafts=drafts;this.publications=publications;this.discounts=discounts;this.defaultTheme=defaultTheme;
 }

 // ------------------------------------------------------------------ public
 @Transactional(readOnly=true) public MobileConfig live(){
  return publications.findFirstByActiveTrue().map(p->p.payload).orElseThrow(()->new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mobile configuration has not been published yet"));
 }
 /** Server-side enforcement of feature flags (a hidden button is not a security boundary). */
 @Transactional(readOnly=true) public boolean enabled(String flag){
  return publications.findFirstByActiveTrue().map(p->p.payload.flags().asMap().getOrDefault(flag,true)).orElse(true);
 }

 // ------------------------------------------------------------------ themes
 public static ThemeView view(MobileTheme t,Instant now){return new ThemeView(t.id,t.name,t.homeTitle,t.heroSubtitle,t.motif,t.offerCode,t.tokens,t.startsAt,t.endsAt,t.scheduledAt(now),t.updatedBy,t.updatedAt,t.version);}
 private MobileTheme theme(String id){return themes.findById(id).filter(t->!t.archived).orElseThrow(()->new ApiProblem(HttpStatus.BAD_REQUEST,"UNKNOWN_THEME","Theme "+id+" does not exist"));}

 @Transactional(readOnly=true) public List<ThemeView> themes(){Instant now=Instant.now();return themes.findByArchivedFalseOrderByNameAsc().stream().map(t->view(t,now)).toList();}

 @Transactional public ThemeView createTheme(ThemeInput in,String admin){
  if(in.id()==null)throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_THEME","id is required (lowercase letters, digits, dashes)");
  if(themes.existsById(in.id()))throw new ApiProblem(HttpStatus.CONFLICT,"DUPLICATE_THEME","Theme id "+in.id()+" already exists");
  if(themes.existsByNameIgnoreCase(in.name().trim()))throw new ApiProblem(HttpStatus.CONFLICT,"DUPLICATE_THEME","A theme named "+in.name().trim()+" already exists");
  MobileTheme t=new MobileTheme();t.id=in.id();apply(t,in,admin);return view(themes.saveAndFlush(t),Instant.now());
 }
 @Transactional public ThemeView updateTheme(String id,ThemeInput in,String admin){
  MobileTheme t=themes.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Theme not found"));
  if(themes.existsByNameIgnoreCaseAndIdNot(in.name().trim(),id))throw new ApiProblem(HttpStatus.CONFLICT,"DUPLICATE_THEME","A theme named "+in.name().trim()+" already exists");
  apply(t,in,admin);t.archived=false;return view(t,Instant.now());
 }
 @Transactional public void archiveTheme(String id,String admin){
  MobileTheme t=themes.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Theme not found"));
  boolean inDraft=drafts.findById(MobileConfigDraft.ID).map(d->d.activeThemeId.equals(id)).orElse(false);
  boolean live=publications.findFirstByActiveTrue().map(p->p.themeId.equals(id)).orElse(false);
  if(inDraft||live||id.equals(defaultTheme))throw new ApiProblem(HttpStatus.CONFLICT,"THEME_IN_USE","Theme is live, in the draft or is the default; switch first");
  t.archived=true;t.updatedBy=admin;t.updatedAt=Instant.now();
 }
 private void apply(MobileTheme t,ThemeInput in,String admin){
  if((in.startsAt()==null)!=(in.endsAt()==null))throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_THEME","Provide both startsAt and endsAt, or neither");
  if(in.startsAt()!=null&&!in.endsAt().isAfter(in.startsAt()))throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_THEME","endsAt must be after startsAt");
  String code=PricingService.normalizeCode(in.offerCode());
  if(code!=null&&discounts.findByCode(code).isEmpty())throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_THEME","Offer code "+code+" does not exist");
  t.name=in.name().trim();t.homeTitle=in.homeTitle().trim();t.heroSubtitle=in.heroSubtitle()==null||in.heroSubtitle().isBlank()?null:in.heroSubtitle().trim();
  t.motif=in.motif();t.offerCode=code;t.tokens=in.tokens();t.startsAt=in.startsAt();t.endsAt=in.endsAt();t.updatedBy=admin;t.updatedAt=Instant.now();
 }

 // ------------------------------------------------------------------ draft
 private MobileConfigDraft lockedDraft(){return drafts.lock(MobileConfigDraft.ID).orElseThrow(()->new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mobile configuration is not initialised"));}
 private int liveVersion(){return publications.findFirstByActiveTrue().map(p->p.configVersion).orElse(0);}

 @Transactional(readOnly=true) public MobileConfig draft(){
  MobileConfigDraft d=drafts.findById(MobileConfigDraft.ID).orElseThrow(()->new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mobile configuration is not initialised"));
  return render(d,theme(d.activeThemeId),liveVersion(),Instant.now());
 }

 @Transactional public MobileConfig saveDraft(DraftInput in,String admin){
  MobileConfigDraft d=lockedDraft();
  Map<String,String> titles=new LinkedHashMap<>(d.payload.titles());
  if(in.titles()!=null)in.titles().forEach((k,v)->{
   if(!TITLE_KEYS.contains(k))throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_CONFIG","Unknown title "+k);
   if(v==null||v.isBlank())throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_CONFIG","Title "+k+" cannot be blank");
   titles.put(k,v.trim());
  });
  if(in.activeThemeId()!=null&&!in.activeThemeId().equals(d.activeThemeId)){
   MobileTheme t=theme(in.activeThemeId());d.activeThemeId=t.id;
   if(in.titles()==null||!in.titles().containsKey("home"))titles.put("home",t.homeTitle); // campaign title follows the theme
  }
  Map<String,Boolean> flags=new LinkedHashMap<>(d.payload.flags().asMap());
  if(in.flags()!=null)in.flags().forEach((k,v)->{
   if(!flags.containsKey(k)||v==null)throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_CONFIG","Unknown flag "+k);
   flags.put(k,v);
  });
  List<Section> sections=new ArrayList<>(d.payload.sections());
  if(in.sections()!=null)for(SectionPatch p:in.sections()){
   int i=indexOf(sections,p.id());
   if(i<0)throw new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_CONFIG","Unknown section "+p.id());
   Section s=sections.get(i);
   sections.set(i,new Section(s.id(),s.type(),p.enabled()==null?s.enabled():p.enabled(),p.order()==null?s.order():p.order(),
    p.title()==null?s.title():p.title().trim(),p.subtitle()==null?s.subtitle():p.subtitle().trim(),s.background(),s.cta(),s.items()));
  }
  d.payload=new DraftPayload(FeatureFlags.of(flags),titles,d.payload.tabs(),sections);
  d.updatedBy=admin;d.updatedAt=Instant.now();
  return render(d,theme(d.activeThemeId),liveVersion(),Instant.now());
 }
 private static int indexOf(List<Section> list,String id){for(int i=0;i<list.size();i++)if(list.get(i).id().equals(id))return i;return -1;}

 // ------------------------------------------------------------------ publish
 @Transactional public MobileConfig publish(String admin){MobileConfigDraft d=lockedDraft();return doPublish(d,admin);}

 /** Used by the campaign scheduler: switch the draft to a theme and publish atomically. */
 @Transactional public MobileConfig publishTheme(String themeId,String actor){
  MobileConfigDraft d=lockedDraft();MobileTheme t=theme(themeId);
  Map<String,String> titles=new LinkedHashMap<>(d.payload.titles());titles.put("home",t.homeTitle);
  d.activeThemeId=t.id;d.payload=new DraftPayload(d.payload.flags(),titles,d.payload.tabs(),d.payload.sections());d.updatedBy=actor;d.updatedAt=Instant.now();
  return doPublish(d,actor);
 }

 private MobileConfig doPublish(MobileConfigDraft d,String actor){
  Instant now=Instant.now();
  MobileConfig config=render(d,theme(d.activeThemeId),publications.maxVersion()+1,now);
  validate(config);
  publications.deactivateAll();
  MobileConfigPublication p=new MobileConfigPublication();
  p.configVersion=config.version();p.themeId=config.activeThemeId();p.payload=config;p.active=true;p.publishedBy=actor;p.publishedAt=now;
  publications.saveAndFlush(p);
  log.info("Mobile config v{} published by {} (theme {})",config.version(),actor,config.activeThemeId());
  return config;
 }

 /** Rollback = republish an old snapshot as a new version; the draft follows so the next publish doesn't undo it. */
 @Transactional public MobileConfig rollback(int version,String admin){
  MobileConfigDraft d=lockedDraft();
  MobileConfig old=publications.findByConfigVersion(version).map(p->p.payload).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Version not found"));
  d.activeThemeId=old.activeThemeId();d.payload=new DraftPayload(old.flags(),old.titles(),old.tabs(),old.sections());d.updatedBy=admin;d.updatedAt=Instant.now();
  return doPublish(d,admin);
 }

 @Transactional(readOnly=true) public List<PublicationView> history(int size){
  return publications.findAllByOrderByConfigVersionDesc(PageRequest.of(0,Math.max(1,Math.min(size,100)))).map(p->new PublicationView(p.configVersion,p.themeId,p.payload.themeName(),p.active,p.publishedBy,p.publishedAt)).getContent();
 }

 // ------------------------------------------------------------------ scheduling
 /**
  * Activates a theme whose window contains `now`, unless an admin published manually after the window began.
  * When a scheduler-published campaign ends, reverts to the default theme.
  */
 @Transactional public Optional<MobileConfig> applySchedule(Instant now){
  MobileConfigPublication live=publications.findFirstByActiveTrue().orElse(null);
  if(live==null)return Optional.empty();
  Optional<MobileTheme> due=themes.findByArchivedFalseOrderByNameAsc().stream().filter(t->t.scheduledAt(now)).max(Comparator.comparing((MobileTheme t)->t.startsAt));
  if(due.isPresent()){
   MobileTheme t=due.get();
   boolean manualOverride=!automated(live.publishedBy)&&!live.publishedAt.isBefore(t.startsAt);
   if(!live.themeId.equals(t.id)&&!manualOverride)return Optional.of(publishTheme(t.id,SCHEDULER));
   return Optional.empty();
  }
  if(automated(live.publishedBy)&&!live.themeId.equals(defaultTheme)){
   MobileTheme current=themes.findById(live.themeId).orElse(null);
   if(current==null||current.endsAt==null||!now.isBefore(current.endsAt))return Optional.of(publishTheme(defaultTheme,SCHEDULER));
  }
  return Optional.empty();
 }

 /** Publications made by the scheduler or the seed never block a campaign; an admin's manual publish does. */
 private static boolean automated(String by){return SCHEDULER.equals(by)||"seed".equals(by);}

 // ------------------------------------------------------------------ rendering
 /** Builds the exact payload the app receives from the draft + theme (+ live offer for the strip). */
 MobileConfig render(MobileConfigDraft d,MobileTheme t,int version,Instant now){
  DraftPayload p=d.payload;
  Map<String,String> titles=new LinkedHashMap<>();
  for(String k:List.of("home","explore","wishlist","bookings","profile"))titles.put(k,p.titles().getOrDefault(k,k));
  Optional<Discount> offer=Optional.ofNullable(t.offerCode).flatMap(discounts::findByCode).filter(x->x.liveAt(now));
  List<Section> sections=new ArrayList<>();
  for(Section s:p.sections()){
   Section out=s;
   if("hero_banner".equals(s.type())){
    Background bg="image".equals(s.background()==null?null:s.background().kind())?s.background():new Background("gradient",t.tokens.primary()+","+t.tokens.secondary());
    out=new Section(s.id(),s.type(),s.enabled(),s.order(),titles.get("home"),t.heroSubtitle!=null?t.heroSubtitle:s.subtitle(),bg,s.cta(),s.items());
   } else if("offer_strip".equals(s.type())&&offer.isPresent()){
    Discount o=offer.get();
    String title=o.name+" · "+PricingService.label(o)+" · use "+o.code;
    out=new Section(s.id(),s.type(),s.enabled(),s.order(),title,o.description,new Background("gradient",t.tokens.accent()+","+t.tokens.primary()),
     new Cta("View offers","open_offers",null),List.of(new Item(o.code,o.name,o.description,null,"tag",null,null,o.code,null,null)));
   }
   sections.add(out);
  }
  sections.sort(Comparator.comparingInt(Section::order));
  return new MobileConfig(version,SCHEMA_VERSION,t.id,t.name,t.motif.name(),t.tokens,p.flags(),titles,p.tabs(),sections,now);
 }

 /** Defensive check before anything goes live (types, screens, CTAs, icons, home tab). */
 static void validate(MobileConfig c){
  List<String> errors=new ArrayList<>();
  if(c.tabs().stream().noneMatch(t->"home".equals(t.screen())&&t.enabled()))errors.add("home tab must be present and enabled");
  c.tabs().forEach(t->{if(!TAB_SCREENS.contains(t.screen()))errors.add("tab screen "+t.screen());if(t.icon()!=null&&!ICONS.contains(t.icon()))errors.add("tab icon "+t.icon());});
  Set<String> ids=new HashSet<>();
  c.sections().forEach(s->{
   if(!ids.add(s.id()))errors.add("duplicate section "+s.id());
   if(!SECTION_TYPES.contains(s.type()))errors.add("section type "+s.type());
   if(s.cta()!=null&&!CTA_ACTIONS.contains(s.cta().action()))errors.add("cta "+s.cta().action());
  });
  if(!errors.isEmpty())throw new ApiProblem(HttpStatus.UNPROCESSABLE_ENTITY,"INVALID_CONFIG","Configuration rejected: "+String.join(", ",errors));
 }
}
