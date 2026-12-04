package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.dto.ApiDtos.*;
import com.TravelWebsite.GetAwayGuru.model.*;
import com.TravelWebsite.GetAwayGuru.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import com.TravelWebsite.GetAwayGuru.controller.ApiProblem;
import java.math.BigDecimal;
import java.util.*;
@Service
public class BookingService {
 private final BookingRepository bookings; private final UserRepository users; private final PackageService packages; private final PaymentService payments; private final PricingService pricing; private final MobileConfigService config; private final Simulation simulation;
 public BookingService(BookingRepository bookings,UserRepository users,PackageService packages,PaymentService payments,PricingService pricing,MobileConfigService config,Simulation simulation){this.bookings=bookings;this.users=users;this.packages=packages;this.payments=payments;this.pricing=pricing;this.config=config;this.simulation=simulation;}
 private BookingView view(Booking b){return new BookingView(b.id,b.holidayPackage.getId(),b.packageName,b.location,b.unitPrice,b.travellers,b.travelDate,b.totalAmount,b.currency,b.status,b.paymentMode,b.orderId,b.paymentId,b.createdAt,b.paidAt,b.originalAmount,b.discountAmount,b.couponCode,b.cancelledAt,cancellable(b));}
 /** Confirmed trips can be cancelled until the day before travel. */
 private static boolean cancellable(Booking b){return b.status==Booking.Status.CONFIRMED&&b.travelDate.isAfter(java.time.LocalDate.now());}
 private Checkout checkout(Booking b){return new Checkout(view(b),b.paymentMode==payments.mode()?payments.keyId():null,payments.paise(b));}
 private Booking owned(Long user,Long id){return bookings.lockOwned(id,user).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found"));}
 @Transactional public Checkout create(Long userId,BookingInput input){if(!config.enabled("booking"))throw new ApiProblem(HttpStatus.FORBIDDEN,"FEATURE_DISABLED","Booking is temporarily disabled");simulation.beforeBooking();String coupon=PricingService.normalizeCode(input.couponCode());User u=users.lockUser(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));
  var old=bookings.findByUserIdAndRequestId(userId,input.requestId().toString());if(old.isPresent()){Booking b=old.get();if(!b.holidayPackage.getId().equals(input.packageId())||!b.travelDate.equals(input.travelDate())||b.travellers!=input.travellers()||!Objects.equals(b.couponCode,coupon))throw new ResponseStatusException(HttpStatus.CONFLICT,"Request ID already used with different details");return checkout(b);}
  HolidayPackage p=packages.active(input.packageId());
  // Server-side pricing: automatic sale + coupon (coupon row locked so usage limits hold under concurrency).
  PricingService.Quote q=pricing.price(p,input.travellers(),coupon,userId,Instant.now(),true);
  Booking b=new Booking();b.user=u;b.holidayPackage=p;b.requestId=input.requestId().toString();b.packageName=p.name;b.location=p.location;b.unitPrice=q.saleUnitPrice();b.travellers=input.travellers();b.travelDate=input.travelDate();
  b.originalAmount=q.subtotal();b.discountAmount=q.discountTotal();b.couponCode=q.coupon()==null?null:coupon;b.totalAmount=q.total();b.paymentMode=payments.mode();bookings.saveAndFlush(b);pricing.redeem(q,u,b);b.orderId=payments.createOrder(b);return checkout(b);
 }
 @Transactional(readOnly=true) public PageView<BookingView> history(Long user,int page,int size){return PageView.of(bookings.findByUserIdOrderByCreatedAtDescIdDesc(user,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)))).map(this::view));}
 @Transactional public Checkout resume(Long user,Long id){Booking b=owned(user,id);if(b.paymentMode!=payments.mode()||b.status!=Booking.Status.PENDING_PAYMENT)throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking cannot resume checkout");return checkout(b);}
 @Transactional public BookingView verify(Long user,Long id,VerifyPayment input){Booking b=owned(user,id);if(b.paymentMode!=Booking.PaymentMode.RAZORPAY_TEST)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use demo payment endpoint");return confirm(b,input.orderId(),input.paymentId(),input.signature());}
 @Transactional public BookingView demo(Long user,Long id,DemoInput input){Booking b=owned(user,id);if(b.paymentMode!=Booking.PaymentMode.DEMO||payments.mode()!=Booking.PaymentMode.DEMO)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Demo payment disabled");if(b.status==Booking.Status.CONFIRMED)return view(b);if(b.status==Booking.Status.PAYMENT_FAILED)throw new ResponseStatusException(HttpStatus.CONFLICT,"Create a new booking to retry a failed payment");if(!input.success()||simulation.failPayment()){b.status=Booking.Status.PAYMENT_FAILED;return view(b);}String payment="pay_demo_"+UUID.randomUUID();return confirm(b,b.orderId,payment,payments.sign(b.orderId,payment));}
 private BookingView confirm(Booking b,String order,String payment,String signature){payments.verify(b,order,payment,signature);if(b.status==Booking.Status.CONFIRMED){if(Objects.equals(b.paymentId,payment))return view(b);throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking already paid");}if(b.status!=Booking.Status.PENDING_PAYMENT)throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking is not pending");b.paymentId=payment;b.status=Booking.Status.CONFIRMED;b.paidAt=Instant.now();return view(b);}
 @Transactional public BookingView cancel(Long user,Long id){Booking b=owned(user,id);if(b.status==Booking.Status.CANCELLED)return view(b);if(!cancellable(b))throw new ApiProblem(HttpStatus.CONFLICT,"NOT_CANCELLABLE","This booking can no longer be cancelled");b.status=Booking.Status.CANCELLED;b.cancelledAt=Instant.now();return view(b);}
}
