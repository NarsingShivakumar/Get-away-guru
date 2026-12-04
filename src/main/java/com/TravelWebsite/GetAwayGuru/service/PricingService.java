package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.controller.ApiProblem;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.*;
import com.TravelWebsite.GetAwayGuru.model.*;
import com.TravelWebsite.GetAwayGuru.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
/**
 * Single source of truth for prices. Order: best automatic sale per unit → coupon on the sale subtotal.
 * The total never drops below ₹1 (payment gateways reject zero), and every amount is rounded HALF_UP to paise.
 */
@Service
public class PricingService {
 private static final BigDecimal HUNDRED=BigDecimal.valueOf(100), MIN_TOTAL=new BigDecimal("1.00");
 private final DiscountRepository discounts; private final DiscountRedemptionRepository redemptions;
 public PricingService(DiscountRepository discounts,DiscountRedemptionRepository redemptions){this.discounts=discounts;this.redemptions=redemptions;}

 /** Result of pricing; `coupon` is the managed (possibly locked) entity to redeem on booking. */
 public record Quote(BigDecimal unitPrice,BigDecimal saleUnitPrice,int travellers,BigDecimal subtotal,BigDecimal automaticDiscount,Discount automatic,BigDecimal couponDiscount,Discount coupon,BigDecimal total){
  public BigDecimal discountTotal(){return automaticDiscount.add(couponDiscount);}
 }
 public record Sale(BigDecimal salePrice,String label){}

 public static String normalizeCode(String code){return code==null||code.isBlank()?null:code.trim().toUpperCase(Locale.ROOT);}
 static BigDecimal money(BigDecimal v){return v.setScale(2,RoundingMode.HALF_UP);}

 /** Amount a discount takes off `base`, capped by maxDiscount and by base itself. */
 public static BigDecimal amount(Discount d,BigDecimal base){
  BigDecimal off=d.type==Discount.Type.PERCENT?base.multiply(d.value).divide(HUNDRED,2,RoundingMode.HALF_UP):d.value;
  if(d.maxDiscount!=null)off=off.min(d.maxDiscount);
  return money(off.min(base).max(BigDecimal.ZERO));
 }
 public static String label(Discount d){return d.type==Discount.Type.PERCENT?d.value.stripTrailingZeros().toPlainString()+"% off":"₹"+d.value.stripTrailingZeros().toPlainString()+" off";}

 /** Live automatic sales, fetched once per request and reused for every package on a page. */
 public List<Discount> liveAutomatic(Instant now){return discounts.live(now).stream().filter(Discount::automatic).toList();}

 public Optional<Sale> sale(HolidayPackage p,List<Discount> autos){
  return best(p,autos).map(d->new Sale(money(p.price.subtract(amount(d,p.price))),d.name+" · "+label(d)));
 }
 private Optional<Discount> best(HolidayPackage p,List<Discount> autos){
  return autos.stream().filter(d->d.appliesTo(p)).max(Comparator.comparing((Discount d)->amount(d,p.price)).thenComparing(d->-d.id));
 }

 /**
  * Prices a package. When `forBooking` is true the coupon row is locked (PESSIMISTIC_WRITE) so concurrent
  * bookings cannot exceed usageLimit; call inside the booking transaction.
  */
 public Quote price(HolidayPackage p,int travellers,String couponCode,Long userId,Instant now,boolean forBooking){
  BigDecimal unit=money(p.price), qty=BigDecimal.valueOf(travellers);
  Optional<Discount> auto=best(p,liveAutomatic(now));
  BigDecimal autoPerUnit=auto.map(d->amount(d,unit)).orElse(BigDecimal.ZERO);
  BigDecimal saleUnit=money(unit.subtract(autoPerUnit));
  BigDecimal subtotal=money(unit.multiply(qty)), afterAuto=money(saleUnit.multiply(qty));
  BigDecimal autoTotal=money(subtotal.subtract(afterAuto));
  String code=normalizeCode(couponCode); Discount coupon=null; BigDecimal couponOff=BigDecimal.ZERO.setScale(2);
  if(code!=null){
   coupon=(forBooking?discounts.lockByCode(code):discounts.findByCode(code)).orElseThrow(()->invalid("Coupon "+code+" does not exist"));
   check(coupon,p,afterAuto,userId,now);
   couponOff=amount(coupon,afterAuto);
  }
  BigDecimal total=money(afterAuto.subtract(couponOff));
  if(total.compareTo(MIN_TOTAL)<0){couponOff=money(afterAuto.subtract(MIN_TOTAL).max(BigDecimal.ZERO));total=money(afterAuto.subtract(couponOff));}
  return new Quote(unit,saleUnit,travellers,subtotal,autoTotal,auto.orElse(null),couponOff,coupon,total);
 }

 private void check(Discount d,HolidayPackage p,BigDecimal base,Long userId,Instant now){
  if(!d.active)throw invalid("Coupon "+d.code+" is not active");
  if(d.startsAt!=null&&now.isBefore(d.startsAt))throw invalid("Coupon "+d.code+" is not live yet");
  if(d.endsAt!=null&&!now.isBefore(d.endsAt))throw invalid("Coupon "+d.code+" has expired");
  if(d.usageLimit!=null&&d.usedCount>=d.usageLimit)throw invalid("Coupon "+d.code+" has been fully redeemed");
  if(!d.appliesTo(p))throw invalid("Coupon "+d.code+" does not apply to this package");
  if(d.minOrderAmount!=null&&base.compareTo(d.minOrderAmount)<0)throw invalid("Add ₹"+d.minOrderAmount.subtract(base).setScale(0,RoundingMode.UP).toPlainString()+" more to use "+d.code);
  if(userId!=null&&d.perUserLimit!=null&&redemptions.countByDiscountIdAndUserId(d.id,userId)>=d.perUserLimit)throw invalid("You have already used "+d.code);
 }
 private static ApiProblem invalid(String reason){return new ApiProblem(HttpStatus.BAD_REQUEST,"INVALID_COUPON",reason);}

 /** Customer-facing breakdown (same numbers the booking will charge). */
 public PriceBreakdown breakdown(HolidayPackage p,Quote q,String currency){
  List<PriceLine> lines=new ArrayList<>();
  lines.add(new PriceLine("₹"+q.unitPrice().toPlainString()+" × "+q.travellers()+(q.travellers()==1?" traveller":" travellers"),q.subtotal()));
  if(q.automatic()!=null&&q.automaticDiscount().signum()>0)lines.add(new PriceLine(q.automatic().name,q.automaticDiscount().negate()));
  if(q.coupon()!=null&&q.couponDiscount().signum()>0)lines.add(new PriceLine("Coupon "+q.coupon().code,q.couponDiscount().negate()));
  return new PriceBreakdown(p.id,q.unitPrice(),q.saleUnitPrice(),q.travellers(),q.subtotal(),q.automaticDiscount(),q.automatic()==null?null:q.automatic().name,
   q.coupon()==null?null:q.coupon().code,q.couponDiscount(),q.total(),currency,lines);
 }

 /** Called by BookingService inside its transaction after the booking row exists. */
 public void redeem(Quote q,User user,Booking booking){
  if(q.coupon()==null||q.couponDiscount().signum()==0)return;
  q.coupon().usedCount++;
  redemptions.save(new DiscountRedemption(q.coupon(),user,booking,q.couponDiscount()));
 }
}
