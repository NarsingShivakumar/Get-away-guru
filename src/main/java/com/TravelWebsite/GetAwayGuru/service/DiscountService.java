package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.controller.ApiProblem;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import com.TravelWebsite.GetAwayGuru.model.*;
import com.TravelWebsite.GetAwayGuru.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
/** Admin management of festive / anniversary / seasonal offers, plus the public offer list and price preview. */
@Service
public class DiscountService {
 private final DiscountRepository repo; private final PricingService pricing; private final PackageService packages;
 public DiscountService(DiscountRepository repo,PricingService pricing,PackageService packages){this.repo=repo;this.pricing=pricing;this.packages=packages;}
 public static DiscountView view(Discount d){return new DiscountView(d.id,d.code,d.name,d.description,d.occasion,d.type,d.value,d.maxDiscount,d.minOrderAmount,d.scope,d.scopeValue,d.startsAt,d.endsAt,d.usageLimit,d.perUserLimit,d.usedCount,d.active,d.automatic(),d.updatedBy,d.updatedAt,d.version);}
 static OfferView offer(Discount d){return new OfferView(d.code,d.name,d.description,d.occasion,PricingService.label(d),d.type,d.value,d.maxDiscount,d.minOrderAmount,d.scope,d.scopeValue,d.endsAt,d.automatic());}
 private Discount any(Long id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Discount not found"));}

 @Transactional(readOnly=true) public List<DiscountView> all(){return repo.findAllByOrderByUpdatedAtDesc().stream().map(DiscountService::view).toList();}
 @Transactional(readOnly=true) public DiscountView get(Long id){return view(any(id));}
 /** Live offers for the app: coupons and automatic sales, best value first. */
 @Transactional(readOnly=true) public List<OfferView> live(){return repo.live(Instant.now()).stream().map(DiscountService::offer).toList();}

 @Transactional public DiscountView save(Long id,DiscountInput in,String admin){
  validate(in);
  Discount d=id==null?new Discount():any(id);
  String code=PricingService.normalizeCode(in.code());
  if(code!=null&&(id==null?repo.existsByCode(code):repo.existsByCodeAndIdNot(code,id)))throw new ApiProblem(HttpStatus.CONFLICT,"DUPLICATE_CODE","Coupon code "+code+" already exists");
  d.code=code;d.name=in.name().trim();d.description=blank(in.description());d.occasion=in.occasion();d.type=in.type();d.value=PricingService.money(in.value());
  d.maxDiscount=in.maxDiscount()==null?null:PricingService.money(in.maxDiscount());d.minOrderAmount=in.minOrderAmount()==null?null:PricingService.money(in.minOrderAmount());
  d.scope=in.scope();d.scopeValue=in.scope()==Discount.Scope.ALL?null:in.scopeValue().trim();d.startsAt=in.startsAt();d.endsAt=in.endsAt();
  d.usageLimit=in.usageLimit();d.perUserLimit=in.perUserLimit();d.active=in.active();d.updatedBy=admin;d.updatedAt=Instant.now();
  return view(repo.saveAndFlush(d));
 }
 @Transactional public DiscountView status(Long id,boolean active,String admin){Discount d=any(id);d.active=active;d.updatedBy=admin;d.updatedAt=Instant.now();return view(d);}

 private void validate(DiscountInput in){
  if(in.type()==Discount.Type.PERCENT&&in.value().compareTo(java.math.BigDecimal.valueOf(90))>0)throw bad("Percentage discounts are capped at 90%");
  if(in.type()==Discount.Type.FLAT&&in.maxDiscount()!=null)throw bad("maxDiscount only applies to percentage discounts");
  if(in.startsAt()!=null&&in.endsAt()!=null&&!in.endsAt().isAfter(in.startsAt()))throw bad("endsAt must be after startsAt");
  if(in.scope()!=Discount.Scope.ALL&&(in.scopeValue()==null||in.scopeValue().isBlank()))throw bad("scopeValue is required for scope "+in.scope());
  if(in.scope()==Discount.Scope.CATEGORY&&Arrays.stream(HolidayPackage.Category.values()).noneMatch(c->c.name().equals(in.scopeValue().trim())))throw bad("Unknown category "+in.scopeValue());
  if(in.scope()==Discount.Scope.PACKAGE&&!in.scopeValue().trim().matches("[0-9]{1,18}"))throw bad("scopeValue must be a package id");
  if(in.code()==null&&in.perUserLimit()!=null)throw bad("perUserLimit needs a coupon code");
 }
 private static String blank(String v){return v==null||v.isBlank()?null:v.trim();}
 private static ApiProblem bad(String reason){return new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_DISCOUNT",reason);}

 @Transactional(readOnly=true) public PriceBreakdown preview(PricePreviewInput in,Long userId){
  HolidayPackage p=packages.active(in.packageId());
  return pricing.breakdown(p,pricing.price(p,in.travellers(),in.couponCode(),userId,Instant.now(),false),"INR");
 }
}
