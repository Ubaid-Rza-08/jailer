package com.ubaid.Jailer.security;

import com.ubaid.Jailer.entity.PrisonerEntity;
import com.ubaid.Jailer.entity.Roles;
import com.ubaid.Jailer.entity.UserEntity;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
public class AuthUtil {
    @Value("${jwt.secret}")
    private String jwtSecretKey;

    @Value("${jwt.access-token-ms}")
    private long accessTokenMillis;

    @Value("${jwt.refresh-token-ms}")
    private long refreshTokenMillis;

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(jwtSecretKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserEntity user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("phoneNumber", user.getPhoneNumber());
        claims.put("firstName", user.getFirstName());
        claims.put("lastName", user.getLastName());
        claims.put("roles", user.getRoles().stream().map(Enum::name).collect(Collectors.toList()));
        claims.put("type", "ADMIN");
        claims.put("primaryRole", "ADMIN"); // Only ADMIN role for users

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getUsername())
                .setIssuer("jailer-system")
                .setAudience("jailer-backend")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenMillis))
                .signWith(getSecretKey())
                .compact();
    }

    public String generateRefreshToken(UserEntity user, String refreshJti) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("phoneNumber", user.getPhoneNumber());
        claims.put("roles", user.getRoles().stream().map(Enum::name).collect(Collectors.toList()));
        claims.put("refreshJti", refreshJti);
        claims.put("type", "ADMIN");
        claims.put("primaryRole", "ADMIN");

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getUsername())
                .setIssuer("jailer-system")
                .setAudience("jailer-backend")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenMillis))
                .signWith(getSecretKey())
                .compact();
    }

    public String generatePrisonerToken(PrisonerEntity prisoner) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("prisonerId", prisoner.getPrisonerId());
        claims.put("prisonerName", prisoner.getPrisonerName());
        claims.put("cardNumber", prisoner.getCardNumber());
        claims.put("type", "PRISONER");
        claims.put("primaryRole", "PRISONER");
        claims.put("roles", List.of("PRISONER"));

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(prisoner.getPrisonerId())
                .setIssuer("jailer-system")
                .setAudience("jailer-backend")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenMillis))
                .signWith(getSecretKey())
                .compact();
    }

    public String getUserIdFromToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            String type = claims.get("type", String.class);
            if (!"ADMIN".equals(type)) {
                log.warn("Token is not an admin token: type={}", type);
                throw new RuntimeException("Token is not an admin token");
            }
            return claims.get("userId", String.class);
        } catch (Exception e) {
            log.error("Failed to extract user ID from token: {}", e.getMessage());
            throw new RuntimeException("Invalid or expired token", e);
        }
    }

    public String getUsernameFromToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.get("username", String.class);
        } catch (Exception e) {
            log.error("Failed to extract username from token: {}", e.getMessage());
            throw new RuntimeException("Invalid or expired token", e);
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.get("roles", List.class);
        } catch (Exception e) {
            log.error("Failed to extract roles from token: {}", e.getMessage());
            throw new RuntimeException("Invalid or expired token", e);
        }
    }

    public String getPrimaryRoleFromToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.get("primaryRole", String.class);
        } catch (Exception e) {
            log.error("Failed to extract primary role from token: {}", e.getMessage());
            throw new RuntimeException("Invalid or expired token", e);
        }
    }

    public String getPrisonerIdFromToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            String type = claims.get("type", String.class);
            if (!"PRISONER".equals(type)) {
                log.warn("Token is not a prisoner token: type={}", type);
                throw new RuntimeException("Token is not a prisoner token");
            }
            return claims.get("prisonerId", String.class);
        } catch (Exception e) {
            log.error("Failed to extract prisoner ID from token: {}", e.getMessage());
            throw new RuntimeException("Invalid or expired token", e);
        }
    }

    public String getTokenType(String token) {
        try {
            log.debug("AuthUtil - Extracting token type from token of length: {}", token.length());
            Claims claims = extractAllClaims(token);
            String type = claims.get("type", String.class);
            log.debug("AuthUtil - Token type extracted: {}", type);
            if (type == null) {
                log.warn("AuthUtil - Token missing 'type' claim");
                throw new RuntimeException("Token missing type claim");
            }
            return type;
        } catch (Exception e) {
            log.error("AuthUtil - Failed to extract token type: {}", e.getMessage(), e);
            throw new RuntimeException("Invalid or expired token", e);
        }
    }

    public String extractAdminIdFromRequest(HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("Missing or invalid Authorization header");
                return null;
            }
            String token = authHeader.substring(7).trim();
            return getUserIdFromToken(token);
        } catch (Exception e) {
            log.error("Failed to extract admin ID from request: {}", e.getMessage());
            return null;
        }
    }

    public String extractUsernameFromRequest(HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                log.warn("Missing or invalid Authorization header");
                return null;
            }
            String token = authHeader.substring(7).trim();
            return getUsernameFromToken(token);
        } catch (Exception e) {
            log.error("Failed to extract username from request: {}", e.getMessage());
            return null;
        }
    }

    public String getCurrentAdminId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof CustomUserPrincipal customUser) {
                    if (customUser.isAdmin()) {
                        return customUser.getId();
                    }
                }
            }
            log.warn("No valid admin authentication found");
            return null;
        } catch (Exception e) {
            log.error("Failed to get current admin ID: {}", e.getMessage());
            return null;
        }
    }

    public String getCurrentUsername() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof CustomUserPrincipal customUser) {
                    return customUser.getUsername();
                }
            }
            return null;
        } catch (Exception e) {
            log.error("Failed to get current username: {}", e.getMessage());
            return null;
        }
    }

    public Map<String, Object> extractClaimsFromToken(String token) throws Exception {
        Claims claims = extractAllClaims(token);
        return new HashMap<>(claims);
    }

    public Claims extractAllClaims(String token) throws Exception {
        try {
            log.debug("AuthUtil - Parsing JWT token...");
            Claims claims = Jwts.parser()
                    .verifyWith(getSecretKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            log.debug("AuthUtil - JWT token parsed successfully, subject: {}", claims.getSubject());
            return claims;
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            log.error("AuthUtil - Token expired: {}", e.getMessage());
            throw new Exception("Token expired", e);
        } catch (io.jsonwebtoken.MalformedJwtException e) {
            log.error("AuthUtil - Malformed JWT token: {}", e.getMessage());
            throw new Exception("Malformed JWT token", e);
        } catch (io.jsonwebtoken.SignatureException e) {
            log.error("AuthUtil - Invalid JWT signature: {}", e.getMessage());
            throw new Exception("Invalid JWT signature", e);
        } catch (Exception e) {
            log.error("AuthUtil - Failed to parse JWT token: {}", e.getMessage(), e);
            throw new Exception("Invalid or expired token", e);
        }
    }

    public boolean validateToken(String token) {
        try {
            extractAllClaims(token);
            return !isTokenExpired(token);
        } catch (Exception e) {
            log.error("Token validation failed: {}", e.getMessage());
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        try {
            return extractExpiration(token).before(new Date());
        } catch (Exception e) {
            log.error("Failed to check token expiration: {}", e.getMessage());
            return true;
        }
    }

    private Date extractExpiration(String token) throws Exception {
        return extractClaims(token, Claims::getExpiration);
    }

    private <T> T extractClaims(String token, Function<Claims, T> claimResolver) throws Exception {
        final Claims claims = extractAllClaims(token);
        return claimResolver.apply(claims);
    }

    // Additional utility methods
    public boolean isAdminToken(String token) {
        try {
            String type = getTokenType(token);
            return "ADMIN".equals(type);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isPrisonerToken(String token) {
        try {
            String type = getTokenType(token);
            return "PRISONER".equals(type);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean hasRole(String token, String role) {
        try {
            List<String> roles = getRolesFromToken(token);
            return roles != null && roles.contains(role);
        } catch (Exception e) {
            return false;
        }
    }

    public Date getTokenExpirationDate(String token) {
        try {
            return extractExpiration(token);
        } catch (Exception e) {
            log.error("Failed to get token expiration date: {}", e.getMessage());
            return null;
        }
    }

    public String getTokenSubject(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.getSubject();
        } catch (Exception e) {
            log.error("Failed to get token subject: {}", e.getMessage());
            return null;
        }
    }
}