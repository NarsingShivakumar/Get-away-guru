package com.TravelWebsite.GetAwayGuru.controller;
import com.TravelWebsite.GetAwayGuru.dto.ApiDtos.*;
import com.TravelWebsite.GetAwayGuru.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/GetAwayGuru")
public class AuthController {
    private final AuthService auth; public AuthController(AuthService auth){this.auth=auth;}
    @PostMapping("/signup") @ResponseStatus(HttpStatus.CREATED) public Message signup(@Valid @RequestBody Signup input){return auth.signup(input);}
    @PostMapping("/login") public Auth login(@Valid @RequestBody Login input){return auth.login(input);}
}
