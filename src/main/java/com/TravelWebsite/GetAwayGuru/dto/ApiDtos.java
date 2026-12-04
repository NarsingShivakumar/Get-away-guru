package com.TravelWebsite.GetAwayGuru.dto;
import com.TravelWebsite.GetAwayGuru.model.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.Page;
public final class ApiDtos {
    private ApiDtos() {}
    public record Signup(@NotBlank @Pattern(regexp="[a-zA-Z0-9_.-]{4,64}") String username,@NotBlank @Email @Size(max=254) String email,@NotBlank @Pattern(regexp="[0-9]{10}") String phoneNumber,@NotBlank @Size(min=8,max=72) String password) {}
    public record Login(@NotBlank @Size(max=64) String username,@NotBlank @Size(max=72) String password) {}
    public record Auth(String accessToken,String tokenType,long expiresIn,String username,User.Role role) {}
    public record Message(String message) {}
    public record PackageInput(@NotBlank @Size(max=160) String name,@NotBlank @Size(max=4000) String description,@NotBlank @Size(max=100) String location,@NotNull HolidayPackage.Category category,@NotNull HolidayPackage.Region region,@NotNull @DecimalMin("1.00") @DecimalMax("10000000.00") @Digits(integer=8,fraction=2) BigDecimal price) {}
    /** price = list price; salePrice/discountLabel are set only while an automatic sale applies (never for admin views). */
    public record PackageView(Long id,String name,String description,String location,HolidayPackage.Category category,HolidayPackage.Region region,BigDecimal price,String imageUrl,boolean active,BigDecimal salePrice,String discountLabel) {}
    public record Destination(String title,HolidayPackage.Region region,String imageUrl) {}
    public record BookingInput(@NotNull @Positive Long packageId,@NotNull @FutureOrPresent LocalDate travelDate,@Min(1) @Max(10) int travellers,@NotNull UUID requestId,@Pattern(regexp="[A-Za-z0-9]{3,32}") String couponCode) {}
    public record VerifyPayment(@NotBlank @Size(max=120) String orderId,@NotBlank @Size(max=120) String paymentId,@NotBlank @Pattern(regexp="[a-fA-F0-9]{64}") String signature) {}
    public record DemoInput(boolean success) {}
    public record BookingView(Long id,Long packageId,String packageName,String location,BigDecimal unitPrice,int travellers,LocalDate travelDate,BigDecimal totalAmount,String currency,Booking.Status status,Booking.PaymentMode paymentMode,String orderId,String paymentId,Instant createdAt,Instant paidAt,BigDecimal originalAmount,BigDecimal discountAmount,String couponCode,Instant cancelledAt,boolean cancellable) {}
    public record Checkout(BookingView booking,String keyId,long amountPaise) {}
    public record PageView<T>(List<T> content,int page,int size,long totalElements,int totalPages) {
        public static <T> PageView<T> of(Page<T> p){return new PageView<>(p.getContent(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages());}
    }
}
