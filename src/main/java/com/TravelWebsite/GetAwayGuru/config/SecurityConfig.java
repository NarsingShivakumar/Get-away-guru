package com.TravelWebsite.GetAwayGuru.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.DispatcherType;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    public static final String ISSUER = "getawayguru";

    private static final int MINIMUM_JWT_KEY_LENGTH = 32;
    private static final int BCRYPT_STRENGTH = 12;
    private static final long CORS_MAX_AGE = 3600L;

    // ========================================
    // JWT SECRET KEY
    // ========================================

    @Bean
    public SecretKey jwtKey(
            @Value("${app.jwt.secret}") String secret
    ) {
        byte[] decodedSecret;

        try {
            decodedSecret = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "JWT_SECRET must be a valid Base64-encoded value",
                    exception
            );
        }

        if (decodedSecret.length < MINIMUM_JWT_KEY_LENGTH) {
            throw new IllegalStateException(
                    "JWT_SECRET must contain at least 32 random bytes"
            );
        }

        return new SecretKeySpec(decodedSecret, "HmacSHA256");
    }

    // ========================================
    // JWT ENCODER
    // ========================================

    @Bean
    public JwtEncoder jwtEncoder(SecretKey secretKey) {
        return new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey)
        );
    }

    // ========================================
    // JWT DECODER
    // ========================================

    @Bean
    public JwtDecoder jwtDecoder(SecretKey secretKey) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(ISSUER)
        );

        return decoder;
    }

    // ========================================
    // PASSWORD ENCODER
    // ========================================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_STRENGTH);
    }

    // ========================================
    // JWT AUTHENTICATION CONVERTER
    // ========================================

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return authenticationConverter;
    }

    // ========================================
    // SECURITY FILTER CHAIN
    // ========================================

    @Bean
    public SecurityFilterChain security(
            HttpSecurity http,
            @Qualifier("cors")
            CorsConfigurationSource corsConfigurationSource,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {

        return http

                // Disable CSRF for stateless Bearer token APIs
                .csrf(csrf -> csrf.disable())

                // Explicitly use the custom CORS configuration
                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource
                ))

                // Disable HTTP session-based authentication
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Configure endpoint authorization
                .authorizeHttpRequests(auth -> auth

                        // Allow framework error dispatches
                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // Allow CORS preflight requests
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Public authentication endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/GetAwayGuru/signup",
                                "/GetAwayGuru/login"
                        ).permitAll()

                        // Public catalog endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/GetAwayGuru/packages",
                                "/GetAwayGuru/packages/**",
                                "/GetAwayGuru/destinations",
                                "/package-images/**"
                        ).permitAll()

                        // Public mobile endpoints (versioned config, live offers, price preview)
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/mobile/config",
                                "/api/v1/offers"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/offers/preview"
                        ).permitAll()

                        // Administrator endpoints
                        .requestMatchers(
                                "/GetAwayGuru/admin/**",
                                "/api/v1/admin/**"
                        ).hasRole("ADMIN")

                        // Customer booking endpoints
                        .requestMatchers(
                                "/GetAwayGuru/bookings",
                                "/GetAwayGuru/bookings/**"
                        ).hasRole("USER")

                        // Deny all unspecified endpoints
                        .anyRequest().denyAll()
                )

                // Configure JWT-based authentication
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                jwtAuthenticationConverter
                        ))
                )

                .build();
    }

    // ========================================
    // CORS CONFIGURATION
    // ========================================

    @Bean("cors")
    public CorsConfigurationSource cors(
            @Value("${app.cors.origins}") String origins
    ) {

        List<String> allowedOrigins = Arrays
                .stream(origins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(allowedOrigins);

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "If-None-Match",
                        "Idempotency-Key"
                )
        );

        configuration.setExposedHeaders(List.of("ETag"));

        configuration.setAllowCredentials(false);
        configuration.setMaxAge(CORS_MAX_AGE);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                configuration
        );

        return source;
    }
}