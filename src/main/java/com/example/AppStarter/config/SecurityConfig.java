package com.example.AppStarter.config;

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

@Configuration
public class SecurityConfig {


    @Autowired
    private JwtAuthenticationEntryPoint point;
    @Autowired
    private RateLimitFilter rateLimitFilter;
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http.csrf(csrf -> csrf.disable())
                .cors(c-> c.disable())
                .authorizeHttpRequests(auth-> auth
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
                http.addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class);
                http.addFilterAfter(jwtAuthenticationFilter(), rateLimitFilter.getClass());
        return http.build();
    }


}