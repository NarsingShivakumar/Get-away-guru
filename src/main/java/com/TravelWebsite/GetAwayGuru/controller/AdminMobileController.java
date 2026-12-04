package com.TravelWebsite.GetAwayGuru.controller;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import com.TravelWebsite.GetAwayGuru.service.DiscountService;
import com.TravelWebsite.GetAwayGuru.service.MobileConfigService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
/** ADMIN-only: themes, draft/publish/rollback, campaign scheduling and discounts. Every write records the admin. */
@RestController @RequestMapping("/api/v1/admin")
public class AdminMobileController {
 private final MobileConfigService config; private final DiscountService discounts;
 public AdminMobileController(MobileConfigService config,DiscountService discounts){this.config=config;this.discounts=discounts;}
 private static String admin(Jwt jwt){String name=jwt.getClaimAsString("username");return name==null?"user-"+jwt.getSubject():name;}

 @GetMapping("/mobile/themes") public List<ThemeView> themes(){return config.themes();}
 @PostMapping("/mobile/themes") @ResponseStatus(HttpStatus.CREATED) public ThemeView createTheme(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ThemeInput input){return config.createTheme(input,admin(jwt));}
 @PutMapping("/mobile/themes/{id}") public ThemeView updateTheme(@AuthenticationPrincipal Jwt jwt,@PathVariable String id,@Valid @RequestBody ThemeInput input){return config.updateTheme(id,input,admin(jwt));}
 @DeleteMapping("/mobile/themes/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void archiveTheme(@AuthenticationPrincipal Jwt jwt,@PathVariable String id){config.archiveTheme(id,admin(jwt));}

 @GetMapping("/mobile/config") public MobileConfig draft(){return config.draft();}
 @PutMapping("/mobile/config") public MobileConfig saveDraft(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody DraftInput input){return config.saveDraft(input,admin(jwt));}
 @PostMapping("/mobile/publish") public MobileConfig publish(@AuthenticationPrincipal Jwt jwt){return config.publish(admin(jwt));}
 @GetMapping("/mobile/publications") public List<PublicationView> history(@RequestParam(defaultValue="20") int size){return config.history(size);}
 @PostMapping("/mobile/publications/{version}/rollback") public MobileConfig rollback(@AuthenticationPrincipal Jwt jwt,@PathVariable int version){return config.rollback(version,admin(jwt));}
 /** Runs the campaign scheduler now (demo/QA); returns the new config or 204 if nothing was due. */
 @PostMapping("/mobile/schedule/run") public org.springframework.http.ResponseEntity<MobileConfig> runSchedule(){
  return config.applySchedule(Instant.now()).map(org.springframework.http.ResponseEntity::ok).orElseGet(()->org.springframework.http.ResponseEntity.noContent().build());
 }

 @GetMapping("/discounts") public List<DiscountView> discounts(){return discounts.all();}
 @GetMapping("/discounts/{id}") public DiscountView discount(@PathVariable Long id){return discounts.get(id);}
 @PostMapping("/discounts") @ResponseStatus(HttpStatus.CREATED) public DiscountView createDiscount(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody DiscountInput input){return discounts.save(null,input,admin(jwt));}
 @PutMapping("/discounts/{id}") public DiscountView updateDiscount(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody DiscountInput input){return discounts.save(id,input,admin(jwt));}
 @PatchMapping("/discounts/{id}/status") public DiscountView status(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestBody DiscountStatus input){return discounts.status(id,input.active(),admin(jwt));}
}
