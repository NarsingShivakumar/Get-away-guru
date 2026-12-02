package com.TravelWebsite.GetAwayGuru.service;
import com.TravelWebsite.GetAwayGuru.config.SecurityConfig;
import com.TravelWebsite.GetAwayGuru.dto.ApiDtos.*;
import com.TravelWebsite.GetAwayGuru.model.User;
import com.TravelWebsite.GetAwayGuru.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service
public class AuthService {
    private final UserRepository users; private final PasswordEncoder encoder; private final JwtEncoder jwt; private final long ttl; private final String adminName; private final WelcomeMail mail; private final String dummyHash;
    public AuthService(UserRepository users,PasswordEncoder encoder,JwtEncoder jwt,@Value("${app.jwt.ttl-minutes}") long ttl,@Value("${app.admin.username}") String adminName,WelcomeMail mail){this.users=users;this.encoder=encoder;this.jwt=jwt;this.ttl=ttl;this.adminName=normalize(adminName);this.mail=mail;this.dummyHash=encoder.encode(UUID.randomUUID().toString());}
    public static String normalize(String name){return name.trim().toLowerCase(Locale.ROOT);}
    public static void validatePassword(String password){if(password.getBytes(StandardCharsets.UTF_8).length>72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password exceeds 72 UTF-8 bytes");}
    public Message signup(Signup input){
        String name=normalize(input.username()); validatePassword(input.password());
        if(name.equals(adminName)||users.existsByUsername(name)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Username already taken");
        User saved=users.saveAndFlush(new User(name,encoder.encode(input.password()),input.email(),input.phoneNumber(),User.Role.USER));
        mail.send(saved.email,saved.username); return new Message("User registered successfully");
    }
    public Auth login(Login input){
        validatePassword(input.password()); User user=users.findByUsername(normalize(input.username())).orElse(null);
        boolean matches=encoder.matches(input.password(),user==null?dummyHash:user.passwordHash);
        if(user==null||!matches) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid username or password");
        Instant now=Instant.now();
        JwtClaimsSet claims=JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).subject(user.id.toString()).issuedAt(now).expiresAt(now.plusSeconds(ttl*60)).id(UUID.randomUUID().toString()).claim("username",user.username).claim("roles",List.of(user.role.name())).build();
        String token=jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        return new Auth(token,"Bearer",ttl*60,user.username,user.role);
    }
}
