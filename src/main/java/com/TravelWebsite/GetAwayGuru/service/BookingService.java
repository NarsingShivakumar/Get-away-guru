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
import java.math.BigDecimal;
import java.util.*;
@Service
public class BookingService {
 private final BookingRepository bookings; private final UserRepository users; private final PackageService packages; private final PaymentService payments;
 public BookingService(BookingRepository bookings,UserRepository users,PackageService packages,PaymentService payments){this.bookings=bookings;this.users=users;this.packages=packages;this.payments=payments;}
 private BookingView view(Booking b){return new BookingView(b.id,b.holidayPackage.getId(),b.packageName,b.location,b.unitPrice,b.travellers,b.travelDate,b.totalAmount,b.currency,b.status,b.paymentMode,b.orderId,b.paymentId,b.createdAt,b.paidAt);}
 private Checkout checkout(Booking b){return new Checkout(view(b),b.paymentMode==payments.mode()?payments.keyId():null,payments.paise(b));}
 private Booking owned(Long user,Long id){return bookings.lockOwned(id,user).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found"));}
 @Transactional public Checkout create(Long userId,BookingInput input){User u=users.lockUser(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));
  var old=bookings.findByUserIdAndRequestId(userId,input.requestId().toString());if(old.isPresent()){Booking b=old.get();if(!b.holidayPackage.getId().equals(input.packageId())||!b.travelDate.equals(input.travelDate())||b.travellers!=input.travellers())throw new ResponseStatusException(HttpStatus.CONFLICT,"Request ID already used with different details");return checkout(b);}
  HolidayPackage p=packages.active(input.packageId());Booking b=new Booking();b.user=u;b.holidayPackage=p;b.requestId=input.requestId().toString();b.packageName=p.name;b.location=p.location;b.unitPrice=p.price;b.travellers=input.travellers();b.travelDate=input.travelDate();b.totalAmount=p.price.multiply(BigDecimal.valueOf(b.travellers));b.paymentMode=payments.mode();bookings.saveAndFlush(b);b.orderId=payments.createOrder(b);return checkout(b);
 }
 @Transactional(readOnly=true) public PageView<BookingView> history(Long user,int page,int size){return PageView.of(bookings.findByUserIdOrderByCreatedAtDescIdDesc(user,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)))).map(this::view));}
 @Transactional public Checkout resume(Long user,Long id){Booking b=owned(user,id);if(b.paymentMode!=payments.mode()||b.status!=Booking.Status.PENDING_PAYMENT)throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking cannot resume checkout");return checkout(b);}
 @Transactional public BookingView verify(Long user,Long id,VerifyPayment input){Booking b=owned(user,id);if(b.paymentMode!=Booking.PaymentMode.RAZORPAY_TEST)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use demo payment endpoint");return confirm(b,input.orderId(),input.paymentId(),input.signature());}
 @Transactional public BookingView demo(Long user,Long id,DemoInput input){Booking b=owned(user,id);if(b.paymentMode!=Booking.PaymentMode.DEMO||payments.mode()!=Booking.PaymentMode.DEMO)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Demo payment disabled");if(b.status==Booking.Status.CONFIRMED)return view(b);if(b.status==Booking.Status.PAYMENT_FAILED)throw new ResponseStatusException(HttpStatus.CONFLICT,"Create a new booking to retry a failed payment");if(!input.success()){b.status=Booking.Status.PAYMENT_FAILED;return view(b);}String payment="pay_demo_"+UUID.randomUUID();return confirm(b,b.orderId,payment,payments.sign(b.orderId,payment));}
 private BookingView confirm(Booking b,String order,String payment,String signature){payments.verify(b,order,payment,signature);if(b.status==Booking.Status.CONFIRMED){if(Objects.equals(b.paymentId,payment))return view(b);throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking already paid");}if(b.status!=Booking.Status.PENDING_PAYMENT)throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking is not pending");b.paymentId=payment;b.status=Booking.Status.CONFIRMED;b.paidAt=Instant.now();return view(b);}
}
