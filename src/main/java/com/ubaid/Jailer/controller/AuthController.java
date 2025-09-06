package com.ubaid.Jailer.controller;

import com.ubaid.Jailer.dto.*;
import com.ubaid.Jailer.entity.UserEntity;
import com.ubaid.Jailer.security.AuthUtil;
import com.ubaid.Jailer.security.CustomUserPrincipal;
import com.ubaid.Jailer.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {
    private final AuthService authService;
    private final AuthUtil authUtil;

    @PostMapping("/admin/login")
    public ResponseEntity<LoginResponseDto> adminLogin(@RequestBody @Valid AdminLoginRequestDto request) {
        log.info("Admin login attempt for username: {}", request.getUsername());
        return ResponseEntity.ok(authService.adminLogin(request));
//                .thenApply(response -> {
//                    log.info("Admin login successful for username: {}", request.getUsername());
//                    return ResponseEntity.ok(response);
//                })
//                .exceptionally(this::handleException);
    }

    @PostMapping("/prisoner/login")
    public CompletableFuture<ResponseEntity<PrisonerLoginResponseDto>> prisonerLogin(@RequestBody @Valid PrisonerLoginRequestDto request) {
        log.info("Prisoner login attempt for card: {}", request.getCardNumber());
        return authService.prisonerLogin(request)
                .thenApply(response -> {
                    log.info("Prisoner login successful for card: {}", request.getCardNumber());
                    return ResponseEntity.ok(response);
                })
                .exceptionally(this::handleException);
    }

    // PROTECTED ENDPOINT - Only existing admins can create new admins (REQUIRES JWT TOKEN)
    @PostMapping("/admin/signup")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SignupResponseDto> adminSignup(
            @RequestBody @Valid AdminSignupRequestDto request,
            HttpServletRequest httpRequest) {

        log.info("Creating admin with request: {}", request);


            String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        if (adminId == null) {
            log.warn("Unauthorized attempt to create admin");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or missing admin authentication");
        }

            log.info("Admin signup request from admin ID: {}", adminId);

            return ResponseEntity.ok(authService.adminSignup(request, adminId));


    }

    // PUBLIC ENDPOINT - For creating the very first admin (NO TOKEN REQUIRED)
    // This sets createdBy = "System" as requested
    @PostMapping("/admin/first-admin")
    public CompletableFuture<ResponseEntity<SignupResponseDto>> createFirstAdmin(
            @Valid @RequestBody AdminSignupRequestDto request) {
        log.info("First admin creation attempt for username: {}", request.getUsername());
        return authService.createFirstAdmin(request)
                .thenApply(response -> {
                    log.info("First admin created successfully for username: {}", request.getUsername());
                    return ResponseEntity.status(HttpStatus.CREATED).body(response);
                })
                .exceptionally(ex -> {
                    log.error("Auth operation failed", ex);
                    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Auth operation failed", ex);
                });
    }



    @PostMapping("/refresh")
    public CompletableFuture<ResponseEntity<RefreshResponseDto>> refreshToken(@RequestBody @Valid RefreshRequestDto request) {
        log.debug("Refresh token request");
        return authService.refreshAccessToken(request.getRefreshToken())
                .thenApply(response -> {
                    log.debug("Refresh token successful");
                    return ResponseEntity.ok(response);
                })
                .exceptionally(this::handleException);
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserEntity> updateProfile(
            @RequestBody @Valid UpdateUserRequestDto request,
            HttpServletRequest httpRequest) {
        String userId = authUtil.extractAdminIdFromRequest(httpRequest);
        log.info("Profile update attempt for user: {}", userId);

        return ResponseEntity.ok(authService.updateUserProfile(userId, request));

    }
//
//    @GetMapping("/admin/verify")
//    @PreAuthorize("hasRole('ADMIN')")
//    public ResponseEntity<String> verifyAdmin(Authentication authentication) {
//        CustomUserPrincipal userPrincipal = (CustomUserPrincipal) authentication.getPrincipal();
//        log.info("Admin verification for user: {}", userPrincipal.getId());
//        return ResponseEntity.ok("Admin verified successfully");
//    }
//
    private <T> ResponseEntity<T> handleException(Throwable ex) {
        log.error("Auth operation failed", ex);
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;

        if (cause instanceof ResponseStatusException rse) {
            log.error("ResponseStatusException: {} - {}", rse.getStatusCode(), rse.getReason());
            return ResponseEntity.status(rse.getStatusCode()).build();
        } else if (cause instanceof AccessDeniedException) {
            log.error("AccessDeniedException: {}", cause.getMessage());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } else if (cause instanceof BadCredentialsException) {
            log.error("BadCredentialsException: {}", cause.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        } else if (cause instanceof IllegalArgumentException) {
            log.error("IllegalArgumentException: {}", cause.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        } else {
            log.error("Unknown exception: {}", cause.getMessage(), cause);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
