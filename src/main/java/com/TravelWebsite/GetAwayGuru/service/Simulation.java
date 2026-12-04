package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.controller.ApiProblem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.util.Locale;
/**
 * Demo switch to force booking outcomes from the server (never from the app):
 * SIMULATE_BOOKING = none | conflict | payment-failed | server-error.
 * conflict → 409 SOLD_OUT on create, payment-failed → demo payment marks PAYMENT_FAILED, server-error → 503.
 */
@Component
public class Simulation {
    public enum Outcome { NONE, CONFLICT, PAYMENT_FAILED, SERVER_ERROR }
    private static final Logger log=LoggerFactory.getLogger(Simulation.class);
    public final Outcome outcome;
    public Simulation(@Value("${app.simulation.booking:none}") String value){
        this.outcome=switch(value.trim().toLowerCase(Locale.ROOT)){
            case "none","" -> Outcome.NONE;
            case "conflict" -> Outcome.CONFLICT;
            case "payment-failed" -> Outcome.PAYMENT_FAILED;
            case "server-error" -> Outcome.SERVER_ERROR;
            default -> throw new IllegalStateException("SIMULATE_BOOKING must be none, conflict, payment-failed or server-error");
        };
        if(outcome!=Outcome.NONE)log.warn("Booking simulation ACTIVE: {} — do not use in production",outcome);
    }
    public void beforeBooking(){
        if(outcome==Outcome.CONFLICT)throw new ApiProblem(HttpStatus.CONFLICT,"SOLD_OUT","Someone just booked the last spot on this departure. Pick another date.");
        if(outcome==Outcome.SERVER_ERROR)throw new ApiProblem(HttpStatus.SERVICE_UNAVAILABLE,"UNAVAILABLE","Booking service is temporarily unavailable. Please retry.");
    }
    public boolean failPayment(){return outcome==Outcome.PAYMENT_FAILED;}
}
