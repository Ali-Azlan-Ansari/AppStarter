package com.example.AppStarter.config;

import com.example.AppStarter.components.AuthRateLimitFilter;
import com.example.AppStarter.components.JwtAuthenticationEntryPoint;
import com.example.AppStarter.components.JwtAuthenticationFilter;
import com.example.AppStarter.components.RateLimitFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;

@Component
public class SecurityConfig {

    private final JwtAuthenticationEntryPoint point;
    private final RateLimitFilter rateLimitFilter;
    private final AuthRateLimitFilter authRateLimitFilter;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationEntryPoint point,
                          RateLimitFilter rateLimitFilter,
                          AuthRateLimitFilter authRateLimitFilter,
                          JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.point = point;
        this.rateLimitFilter = rateLimitFilter;
        this.authRateLimitFilter = authRateLimitFilter;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http.csrf(csrf -> csrf.disable())
                .cors(c -> c.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/auth/login",
                                "/auth/generate-otp",
                                "/auth/verify-otp",
                                "/api/user",
                                "/auth/change-password",
                                "/api/user-customer",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(point))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        // Auth-specific rate limit filter (stricter limits for login/OTP endpoints)
        http.addFilterBefore(authRateLimitFilter, UsernamePasswordAuthenticationFilter.class);
        // General rate limit filter for all other endpoints
        http.addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class);
        // JWT authentication filter
        http.addFilterAfter(jwtAuthenticationFilter, RateLimitFilter.class);
        return http.build();
    }
}