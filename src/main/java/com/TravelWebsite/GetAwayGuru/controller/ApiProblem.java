package com.TravelWebsite.GetAwayGuru.controller;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
/** ResponseStatusException with a stable machine-readable code (e.g. INVALID_COUPON) for clients. */
public class ApiProblem extends ResponseStatusException {
    public final String code;
    public ApiProblem(HttpStatus status,String code,String reason){super(status,reason);this.code=code;}
}
