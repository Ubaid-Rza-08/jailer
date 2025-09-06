package com.ubaid.Jailer.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final AuthUtil authUtil;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String requestPath = request.getRequestURI();
        String method = request.getMethod();
        log.debug("Processing request: {} {}", method, requestPath);

        // Skip JWT processing for public endpoints
        if (isPublicEndpoint(requestPath, method)) {
            log.debug("Skipping JWT processing for public endpoint: {} {}", method, requestPath);
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.debug("No Bearer token found, continuing without authentication");
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String token = authHeader.substring(7);
            log.debug("Extracted JWT token, length: {}", token.length());

            // Validate token and extract claims
            if (authUtil.validateToken(token)) {
                Claims claims = authUtil.extractAllClaims(token);
                String tokenType = claims.get("type", String.class);

                log.debug("Token type: {}", tokenType);

                if ("ADMIN".equals(tokenType)) {
                    setAdminAuthentication(claims);
                } else if ("PRISONER".equals(tokenType)) {
                    setPrisonerAuthentication(claims);
                } else {
                    log.warn("Unknown token type: {}", tokenType);
                }
            } else {
                log.warn("Invalid JWT token");
            }

        } catch (Exception e) {
            log.error("JWT processing failed", e);
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private void setAdminAuthentication(Claims claims) {
        try {
            String userId = claims.get("userId", String.class);
            String username = claims.get("username", String.class);
            String firstName = claims.get("firstName", String.class);
            String lastName = claims.get("lastName", String.class);
            String phoneNumber = claims.get("phoneNumber", String.class);

            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);

            if (userId != null && username != null && roles != null && roles.contains("ADMIN")) {
                // Create authorities from roles - only ADMIN role expected
                List<SimpleGrantedAuthority> authorities = List.of(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                );

                // Create custom principal
                CustomUserPrincipal principal = CustomUserPrincipal.builder()
                        .id(userId)
                        .username(username)
                        .firstName(firstName)
                        .lastName(lastName)
                        .phoneNumber(phoneNumber)
                        .roles(List.of("ADMIN"))
                        .type("ADMIN")
                        .enabled(true)
                        .build();

                Authentication authentication = new UsernamePasswordAuthenticationToken(
                        principal, null, authorities);

                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.debug("Set admin authentication for user: {} ({})", username, userId);
            } else {
                log.warn("Invalid admin token claims: userId={}, username={}, roles={}", userId, username, roles);
            }
        } catch (Exception e) {
            log.error("Failed to set admin authentication", e);
        }
    }

    private void setPrisonerAuthentication(Claims claims) {
        try {
            String prisonerId = claims.get("prisonerId", String.class);
            String prisonerName = claims.get("prisonerName", String.class);
            String cardNumber = claims.get("cardNumber", String.class);

            if (prisonerId != null && prisonerName != null) {
                // Create authorities for prisoner - only PRISONER role
                List<SimpleGrantedAuthority> authorities = List.of(
                        new SimpleGrantedAuthority("ROLE_PRISONER")
                );

                // Create custom principal for prisoner
                CustomUserPrincipal principal = CustomUserPrincipal.builder()
                        .id(prisonerId)
                        .username(prisonerName)
                        .firstName(prisonerName)
                        .phoneNumber(cardNumber)
                        .roles(List.of("PRISONER"))
                        .type("PRISONER")
                        .enabled(true)
                        .build();

                Authentication authentication = new UsernamePasswordAuthenticationToken(
                        principal, null, authorities);

                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.debug("Set prisoner authentication for: {} ({})", prisonerName, prisonerId);
            } else {
                log.warn("Invalid prisoner token claims: prisonerId={}, prisonerName={}", prisonerId, prisonerName);
            }
        } catch (Exception e) {
            log.error("Failed to set prisoner authentication", e);
        }
    }

    private boolean isPublicEndpoint(String requestPath, String method) {
        // Auth endpoints
        if (requestPath.matches(".*/auth/(admin/login|prisoner/login|admin/first-admin|admin/register|refresh)$")) {
            return "POST".equals(method);
        }

        // Public prisoner endpoints
        if (requestPath.matches(".*/prisoners/cardNumber/.*$")) {
            return "GET".equals(method);
        }

        if (requestPath.matches(".*/prisoners/[^/]+$") && !requestPath.contains("/photo") && !requestPath.contains("/card-status")) {
            return "GET".equals(method);
        }

        // Static resources and documentation
        return requestPath.startsWith("/v3/api-docs") ||
                requestPath.startsWith("/swagger-ui") ||
                requestPath.startsWith("/uploads") ||
                requestPath.equals("/favicon.ico") ||
                requestPath.equals("/error") ||
                requestPath.startsWith("/actuator/health") ||
                requestPath.startsWith("/actuator/info");
    }
}