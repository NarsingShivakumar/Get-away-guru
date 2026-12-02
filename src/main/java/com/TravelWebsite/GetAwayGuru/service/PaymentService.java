package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.model.Booking;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
@Service
public class PaymentService {
 private final Booking.PaymentMode mode; private final String secret; private final String keyId; private final RestClient client;
 public PaymentService(@Value("${app.payment.mode}") String mode,@Value("${app.payment.demo-secret}") String demoSecret,@Value("${app.payment.key-id}") String keyId,@Value("${app.payment.key-secret}") String keySecret){
  this.keyId=keyId;this.mode=switch(mode){case "demo"->Booking.PaymentMode.DEMO;case "razorpay-test"->Booking.PaymentMode.RAZORPAY_TEST;default->throw new IllegalStateException("Only demo or razorpay-test modes are permitted");};
  this.secret=this.mode==Booking.PaymentMode.DEMO?demoSecret:keySecret;
  if(secret.length()<16)throw new IllegalStateException("Set payment secret (at least 16 characters)");
  if(this.mode==Booking.PaymentMode.RAZORPAY_TEST&&!keyId.startsWith("rzp_test_"))throw new IllegalStateException("Only Razorpay test keys are accepted");
  this.client=RestClient.builder().baseUrl("https://api.razorpay.com/v1").defaultHeaders(h->h.setBasicAuth(keyId,keySecret)).build();
 }
 public Booking.PaymentMode mode(){return mode;}
 public String keyId(){return mode==Booking.PaymentMode.DEMO?null:keyId;}
 public long paise(Booking b){return b.totalAmount.movePointRight(2).longValueExact();}
 public String createOrder(Booking b){if(mode==Booking.PaymentMode.DEMO)return "order_demo_"+UUID.randomUUID();try{JsonNode result=client.post().uri("/orders").contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(Map.of("amount",paise(b),"currency",b.currency,"receipt","booking_"+b.id)).retrieve().body(JsonNode.class);if(result==null||!result.hasNonNull("id"))throw new IllegalStateException();return result.get("id").asText();}catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Unable to create test payment order");}}
 public String sign(String order,String payment){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return HexFormat.of().formatHex(mac.doFinal((order+"|"+payment).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException("Unable to sign payment",e);}}
 public void verify(Booking b,String order,String payment,String signature){
  if(b.paymentMode!=mode||!Objects.equals(b.orderId,order)||!MessageDigest.isEqual(sign(b.orderId,payment).getBytes(StandardCharsets.US_ASCII),signature.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid payment signature or order");
  if(mode==Booking.PaymentMode.RAZORPAY_TEST){try{JsonNode p=client.get().uri("/payments/{id}",payment).retrieve().body(JsonNode.class);if(p==null||!order.equals(p.path("order_id").asText())||paise(b)!=p.path("amount").asLong()||!b.currency.equals(p.path("currency").asText())||!"captured".equals(p.path("status").asText()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Payment is not captured or does not match booking");}catch(ResponseStatusException e){throw e;}catch(RuntimeException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Unable to verify test payment");}}
 }
}
