package com.TravelWebsite.GetAwayGuru.controller;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import com.TravelWebsite.GetAwayGuru.service.DiscountService;
import com.TravelWebsite.GetAwayGuru.service.MobileConfigService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
/** Public mobile endpoints: versioned config (ETag), live offers and price preview. */
@RestController @RequestMapping("/api/v1")
public class MobileController {
 private final MobileConfigService config; private final DiscountService discounts;
 public MobileController(MobileConfigService config,DiscountService discounts){this.config=config;this.discounts=discounts;}
 @GetMapping("/mobile/config") public ResponseEntity<MobileConfig> config(@RequestParam(defaultValue="en") String locale,@RequestHeader(value=HttpHeaders.IF_NONE_MATCH,required=false) String ifNoneMatch){
  MobileConfig c=config.live();String etag="\"cfg-"+c.version()+"\"";
  if(etag.equals(ifNoneMatch))return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).cacheControl(CacheControl.noCache()).build();
  return ResponseEntity.ok().eTag(etag).cacheControl(CacheControl.noCache()).body(c);
 }
 @GetMapping("/offers") public List<OfferView> offers(){return discounts.live();}
 @PostMapping("/offers/preview") public PriceBreakdown preview(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody PricePreviewInput input){return discounts.preview(input,jwt==null?null:Long.valueOf(jwt.getSubject()));}
}
