package com.klu.insurance.settlement;

import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService,
                                         ServiceJwtService serviceJwtService) throws Exception {
        http.csrf(c -> c.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(org.springframework.http.HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(new JwtFilter(jwtService, serviceJwtService), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(a -> a
                    .requestMatchers(HttpMethod.POST, "/settlements", "/settlements/**").hasRole("CLAIM_SERVICE")
                    .requestMatchers(HttpMethod.GET, "/settlements/**").hasRole("CLAIM_SERVICE")
                    .anyRequest().denyAll());
        return http.build();
    }
    static class JwtFilter extends OncePerRequestFilter {
        private final JwtService jwtService;
        private final ServiceJwtService serviceJwtService;
        JwtFilter(JwtService jwtService, ServiceJwtService serviceJwtService) {
            this.jwtService = jwtService;
            this.serviceJwtService = serviceJwtService;
        }
        @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7);
                if (serviceJwtService.isTrustedClaimService(token)) {
                    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                            "CLAIM-SERVICE", null, java.util.List.of(new SimpleGrantedAuthority("ROLE_CLAIM_SERVICE"))));
                } else if ("GET".equals(request.getMethod())) {
                    try {
                        String username = jwtService.username(token);
                        String role = jwtService.role(token);
                        if ("CUSTOMER".equals(role)) {
                            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                                    username, null, java.util.List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
                        }
                    } catch (RuntimeException ignored) { }
                }
            }
            chain.doFilter(request, response);
        }
    }
}
