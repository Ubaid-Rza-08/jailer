package com.ubaid.Jailer.service;

import com.ubaid.Jailer.dto.*;
import com.ubaid.Jailer.entity.PrisonerEntity;
import com.ubaid.Jailer.entity.Roles;
import com.ubaid.Jailer.entity.UserEntity;
import com.ubaid.Jailer.repository.PrisonerRepository;
import com.ubaid.Jailer.repository.RefreshTokenRepository;
import com.ubaid.Jailer.repository.UserRepository;
import com.ubaid.Jailer.security.AuthUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    private final UserRepository userRepository;
    private final PrisonerRepository prisonerRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthUtil authUtil;
    private final AuthenticationManager authenticationManager;

    public LoginResponseDto adminLogin(AdminLoginRequestDto request) {
//        return CompletableFuture.supplyAsync(() -> {
            log.info("Attempting admin login for username: {}", request.getUsername());

            try {
                // Authenticate user
//                Authentication authentication = authenticationManager.authenticate(
//                        new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
//                );

                // Find user
                UserEntity user = userRepository.findByUsername(request.getUsername())
                        .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

                if (!user.isEnabled()) {
                    throw new BadCredentialsException("Account is disabled");
                }

                // Check if user has ADMIN role
                if (!user.getRoles().contains(Roles.ADMIN)) {
                    throw new BadCredentialsException("Access denied: Admin role required");
                }

                // Generate tokens
                String refreshJti = UUID.randomUUID().toString();
                String accessToken = authUtil.generateAccessToken(user);
                String refreshToken = authUtil.generateRefreshToken(user, refreshJti);

                // Save refresh token
                refreshTokenRepository.saveRefreshToken(refreshJti, user.getId(),
                        new Date(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000)); // 7 days

                log.info("Admin login successful for username: {}", request.getUsername());
                return new LoginResponseDto(accessToken, refreshToken, user.getId());
            } catch (Exception e) {
                log.error("Authentication failed for username: {}", request.getUsername(), e);
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials", e);
            }

    }

    public CompletableFuture<PrisonerLoginResponseDto> prisonerLogin(PrisonerLoginRequestDto request) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Attempting prisoner login for card: {}", request.getCardNumber());

            try {
                PrisonerEntity prisoner = prisonerRepository.findByCardNumber(request.getCardNumber())
                        .orElseThrow(() -> new BadCredentialsException("Invalid card number"));

                // Verify admission date
                if (!request.getAdmissionDate().equals(prisoner.getAdmissionDate())) {
                    throw new BadCredentialsException("Invalid admission date");
                }

                // Check if card is active
                if (Boolean.FALSE.equals(prisoner.getCardStatus())) {
                    throw new BadCredentialsException("Card is inactive");
                }

                // Generate prisoner token
                String token = authUtil.generatePrisonerToken(prisoner);

                log.info("Prisoner login successful for card: {}", request.getCardNumber());
                return new PrisonerLoginResponseDto(token, prisoner.getPrisonerId(),
                        prisoner.getCardNumber(), prisoner.getPrisonerName(), prisoner.getPhotoUrl());

            } catch (BadCredentialsException e) {
                log.error("Prisoner authentication failed for card: {}", request.getCardNumber());
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, e.getMessage());
            } catch (Exception e) {
                log.error("Prisoner login failed for card: {}", request.getCardNumber(), e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Login failed");
            }
        });
    }

    public SignupResponseDto adminSignup(AdminSignupRequestDto request, String createdByAdminId) {

            log.info("Creating new admin: {}", request.getUsername());

            try {
                // Validate password
                if (request.getPassword() == null || request.getPassword().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password cannot be empty");
                }

                // Check if username already exists
                if (userRepository.findByUsername(request.getUsername()).isPresent()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
                }

                // Create new admin user
                UserEntity admin = UserEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .username(request.getUsername())
                        .password(passwordEncoder.encode(request.getPassword()))
                        .phoneNumber(request.getPhoneNumber())
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .createdBy(createdByAdminId)
                        .createdAt(new Date())
                        .updatedAt(new Date())
                        .enabled(true)
                        .build();

                // Add ADMIN role
                admin.addRole(Roles.ADMIN);

                // Save user
                UserEntity savedAdmin = userRepository.save(admin);

                log.info("Successfully created admin: {}", savedAdmin.getUsername());
                return new SignupResponseDto(
                        savedAdmin.getId(),
                        savedAdmin.getUsername(),
                        "Admin created successfully",
                        createdByAdminId
                );

            } catch (IllegalArgumentException e) {
                log.error("Admin creation failed: {}", e.getMessage());
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
            } catch (Exception e) {
                log.error("Admin creation failed for username: {}", request.getUsername(), e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create admin");
            }

    }

    // In AuthService.java, update createFirstAdmin
    public CompletableFuture<SignupResponseDto> createFirstAdmin(AdminSignupRequestDto request) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Creating first admin: {}", request.getUsername());

            // Validate password
            if (request.getPassword() == null || request.getPassword().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password cannot be empty");
            }

            // Check if any admin exists
            long adminCount = userRepository.countByRolesContains(Roles.ADMIN);
            if (adminCount > 0) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "First admin can only be created once");
            }

            // Check if username exists
            if (userRepository.existsByUsername(request.getUsername())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
            }

            // Create UserEntity
            UserEntity user = UserEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .username(request.getUsername())
                    .password(passwordEncoder.encode(request.getPassword())) // Encode password
                    .phoneNumber(request.getPhoneNumber())
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .createdBy("System")
                    .createdAt(new Date())
                    .updatedAt(new Date())
                    .enabled(true)
                    .build();

            // Add ADMIN role
            user.addRole(Roles.ADMIN);

            // Save user
            user = userRepository.save(user);

            // Map to response DTO
            return new SignupResponseDto(
                    user.getId(),
                    user.getUsername(),
                    "Admin created successfully",
                    user.getCreatedBy()
            );
        }).exceptionally(ex -> {
            log.error("First admin creation failed for username: {}", request.getUsername(), ex);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create first admin", ex);
        });
    }

    public CompletableFuture<SignupResponseDto> publicAdminRegister(AdminSignupRequestDto request) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Public admin registration: {}", request.getUsername());

            try {
                // Check if username already exists
                if (userRepository.findByUsername(request.getUsername()).isPresent()) {
                    throw new IllegalArgumentException("Username already exists");
                }

                // Create admin user with "System" as createdBy
                UserEntity admin = UserEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .username(request.getUsername())
                        .password(passwordEncoder.encode(request.getPassword()))
                        .phoneNumber(request.getPhoneNumber())
                        .firstName(request.getFirstName())
                        .lastName(request.getLastName())
                        .roles(List.of(Roles.ADMIN))
                        .enabled(true)
                        .createdBy("System")
                        .createdAt(new Date())
                        .updatedAt(new Date())
                        .build();

                UserEntity savedAdmin = userRepository.save(admin);

                log.info("Successfully registered admin: {}", savedAdmin.getUsername());
                return new SignupResponseDto(savedAdmin.getId(), savedAdmin.getUsername(),
                        "Admin registered successfully", "System");

            } catch (IllegalArgumentException e) {
                log.error("Public admin registration failed: {}", e.getMessage());
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
            } catch (Exception e) {
                log.error("Public admin registration failed for username: {}", request.getUsername(), e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to register admin");
            }
        });
    }

    public CompletableFuture<RefreshResponseDto> refreshAccessToken(String refreshToken) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.debug("Refreshing access token");

                // Validate refresh token and extract claims
                Map<String, Object> claims = authUtil.extractClaimsFromToken(refreshToken);
                String userId = (String) claims.get("userId");
                String refreshJti = (String) claims.get("refreshJti");

                // Check if refresh token exists and is not revoked
                if (!refreshTokenRepository.isValidRefreshToken(refreshJti, userId)) {
                    throw new BadCredentialsException("Invalid or revoked refresh token");
                }

                // Get user
                UserEntity user = userRepository.findById(userId)
                        .orElseThrow(() -> new BadCredentialsException("User not found"));

                // Generate new tokens
                String newRefreshJti = UUID.randomUUID().toString();
                String newAccessToken = authUtil.generateAccessToken(user);
                String newRefreshToken = authUtil.generateRefreshToken(user, newRefreshJti);

                // Revoke old refresh token and save new one
                refreshTokenRepository.revokeRefreshToken(refreshJti, newRefreshJti);
                refreshTokenRepository.saveRefreshToken(newRefreshJti, userId,
                        new Date(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000));

                log.debug("Access token refreshed successfully");
                return new RefreshResponseDto(newAccessToken, newRefreshToken);

            } catch (BadCredentialsException e) {
                log.error("Token refresh failed: {}", e.getMessage());
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, e.getMessage());
            } catch (Exception e) {
                log.error("Token refresh failed", e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Token refresh failed");
            }
        });
    }

    public UserEntity updateUserProfile(String userId, UpdateUserRequestDto request) {

                UserEntity user = userRepository.findById(userId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

                // Update fields if provided
                if (request.getFirstName() != null) {
                    user.setFirstName(request.getFirstName());
                }
                if (request.getLastName() != null) {
                    user.setLastName(request.getLastName());
                }
                if (request.getPhoneNumber() != null) {
                    user.setPhoneNumber(request.getPhoneNumber());
                }
                if (request.getProfilePhotoUrl() != null) {
                    user.setProfilePhotoUrl(request.getProfilePhotoUrl());
                }
                if (request.getPassword() != null && !request.getPassword().isEmpty()) {
                    user.setPassword(passwordEncoder.encode(request.getPassword()));
                }

                user.setUpdatedAt(new Date());
                return userRepository.save(user);


    }

    // Prisoner Management Methods
    public PrisonerEntity createPrisoner(PrisonerEntity prisoner, jakarta.servlet.http.HttpServletRequest httpRequest) {

                // Generate prisoner ID if not provided
                if (prisoner.getPrisonerId() == null || prisoner.getPrisonerId().isEmpty()) {
                    prisoner.setPrisonerId("PR" + System.currentTimeMillis());
                }

                // Generate card number if not provided
                if (prisoner.getCardNumber() == null || prisoner.getCardNumber().isEmpty()) {
                    prisoner.setCardNumber("CARD" + System.currentTimeMillis());
                }

                // Set default card status to active
                if (prisoner.getCardStatus() == null) {
                    prisoner.setCardStatus(true);
                }

                return prisonerRepository.save(prisoner);


    }

    public CompletableFuture<PrisonerEntity> getPrisonerProfile(String prisonerId) {
        return CompletableFuture.supplyAsync(() -> {
            return prisonerRepository.findByPrisonerId(prisonerId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prisoner not found"));
        });
    }

    public CompletableFuture<PrisonerEntity> getPrisonerByCardNumber(String cardNumber) {
        return CompletableFuture.supplyAsync(() -> {
            return prisonerRepository.findByCardNumber(cardNumber)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prisoner not found"));
        });
    }

    public List<PrisonerEntity> getAllPrisoners(String adminId, Pageable pageable) {

                return prisonerRepository.findAll(pageable).getContent();

    }

    public PrisonerEntity updatePrisoner(String prisonerId, PrisonerEntity updatedPrisoner, String adminId) {

                PrisonerEntity existing = prisonerRepository.findByPrisonerId(prisonerId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prisoner not found"));

                // Update fields
                existing.setPrisonerName(updatedPrisoner.getPrisonerName());
                existing.setFatherHusbandName(updatedPrisoner.getFatherHusbandName());
                existing.setMotherName(updatedPrisoner.getMotherName());
                existing.setGender(updatedPrisoner.getGender());
                existing.setAge(updatedPrisoner.getAge());
                existing.setIdProof(updatedPrisoner.getIdProof());
                existing.setIdNumber(updatedPrisoner.getIdNumber());
                existing.setReligion(updatedPrisoner.getReligion());
                existing.setNationality(updatedPrisoner.getNationality());
                existing.setState(updatedPrisoner.getState());
                existing.setDistrict(updatedPrisoner.getDistrict());
                existing.setAddress(updatedPrisoner.getAddress());
                existing.setIdentificationMark(updatedPrisoner.getIdentificationMark());
                existing.setPrisonerType(updatedPrisoner.getPrisonerType());
                existing.setSecurityType(updatedPrisoner.getSecurityType());
                existing.setEntryType(updatedPrisoner.getEntryType());
                existing.setCallNumber1(updatedPrisoner.getCallNumber1());
                existing.setCallName1(updatedPrisoner.getCallName1());
                existing.setCallNumber2(updatedPrisoner.getCallNumber2());
                existing.setCallName2(updatedPrisoner.getCallName2());
                existing.setCallNumber3(updatedPrisoner.getCallNumber3());
                existing.setCallName3(updatedPrisoner.getCallName3());
                existing.setUpdatedAt(new Date());

                return prisonerRepository.save(existing);


    }

    public CompletableFuture<Boolean> deletePrisoner(String prisonerId, String adminId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (prisonerRepository.findByPrisonerId(prisonerId).isPresent()) {
                    prisonerRepository.deleteByPrisonerId(prisonerId);
                    return true;
                } else {
                    return false;
                }
            } catch (Exception e) {
                log.error("Failed to delete prisoner: {}", prisonerId, e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete prisoner");
            }
        });
    }

    public Map<String, Object> getPrisonerStatistics() {

                Map<String, Object> stats = new HashMap<>();
                stats.put("totalPrisoners", prisonerRepository.count());
                stats.put("activePrisoners", prisonerRepository.countByCardStatus(true));
                stats.put("inactivePrisoners", prisonerRepository.countByCardStatus(false));
                stats.put("maleCount", prisonerRepository.countByGender("Male"));
                stats.put("femaleCount", prisonerRepository.countByGender("Female"));
                return stats;

    }

    public CompletableFuture<Boolean> updatePrisonerPhotoUrl(String prisonerId, String photoUrl) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Optional<PrisonerEntity> prisonerOpt = prisonerRepository.findByPrisonerId(prisonerId);
                if (prisonerOpt.isPresent()) {
                    PrisonerEntity prisoner = prisonerOpt.get();
                    prisoner.setPhotoUrl(photoUrl);
                    prisoner.setUpdatedAt(new Date());
                    prisonerRepository.save(prisoner);
                    return true;
                } else {
                    return false;
                }
            } catch (Exception e) {
                log.error("Failed to update photo URL for prisoner: {}", prisonerId, e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update photo URL");
            }
        });
    }

    public CompletableFuture<Boolean> updatePrisonerCardStatus(String prisonerId, Boolean cardStatus, String adminId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Optional<PrisonerEntity> prisonerOpt = prisonerRepository.findByPrisonerId(prisonerId);
                if (prisonerOpt.isPresent()) {
                    PrisonerEntity prisoner = prisonerOpt.get();
                    prisoner.setCardStatus(cardStatus);
                    prisoner.setUpdatedAt(new Date());
                    prisonerRepository.save(prisoner);
                    return true;
                } else {
                    return false;
                }
            } catch (Exception e) {
                log.error("Failed to update card status for prisoner: {}", prisonerId, e);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update card status");
            }
        });
    }
}
