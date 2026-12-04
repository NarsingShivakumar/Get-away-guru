package com.TravelWebsite.GetAwayGuru.controller;
import com.TravelWebsite.GetAwayGuru.dto.ApiDtos.*;
import com.TravelWebsite.GetAwayGuru.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/GetAwayGuru/bookings")
public class BookingController {
 private final BookingService service; public BookingController(BookingService service){this.service=service;}
 private Long user(Jwt jwt){return Long.valueOf(jwt.getSubject());}
 @PostMapping public Checkout create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody BookingInput input){return service.create(user(jwt),input);}
 @GetMapping public PageView<BookingView> history(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.history(user(jwt),page,size);}
 @PostMapping("/{id}/checkout") public Checkout resume(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.resume(user(jwt),id);}
 @PostMapping("/{id}/verify") public BookingView verify(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody VerifyPayment input){return service.verify(user(jwt),id,input);}
@PatchMapping("/{id}/cancel") public BookingView cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.cancel(user(jwt),id);}
 @PostMapping("/{id}/demo-payment") public BookingView demo(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody DemoInput input){return service.demo(user(jwt),id,input);}
}
