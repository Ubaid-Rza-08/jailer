package com.ubaid.Jailer.controller;

import com.ubaid.Jailer.dto.CreatePrisonerRequestDto;
import com.ubaid.Jailer.entity.PrisonerEntity;
import com.ubaid.Jailer.repository.PrisonerRepository;
import com.ubaid.Jailer.security.AuthUtil;
import com.ubaid.Jailer.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.AccessDeniedException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/prisoners")
@RequiredArgsConstructor
@Slf4j
public class PrisonerController {
    private final AuthService authService;
    private final ModelMapper modelMapper;
//    private final FirebaseStorageService firebaseStorageService;
    private final AuthUtil authUtil;
    private final PrisonerRepository prisonerRepository;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PrisonerEntity> createPrisoner(
            @RequestBody @Valid CreatePrisonerRequestDto request,
            HttpServletRequest httpRequest) {

        log.info("Creating prisoner with request: {}", request);


//            String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        String adminUsername = authUtil.extractUsernameFromRequest(httpRequest);
            if (adminUsername == null) {
                log.warn("Unauthorized attempt to create prisoner");

            }

            PrisonerEntity prisoner = modelMapper.map(request, PrisonerEntity.class);
            prisoner.setCreatedBy(adminUsername);
            prisoner.setCreatedAt(new Date());
            prisoner.setUpdatedAt(new Date());

            log.info("Mapped prisoner entity: {}", prisoner);

            return ResponseEntity.ok(authService.createPrisoner(prisoner, httpRequest));

    }

    @GetMapping("/search/{name}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PrisonerEntity>> findByPrisonerName(
            @PathVariable String name,
            HttpServletRequest httpRequest) {

        String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        if (adminId == null) {
            log.warn("Unauthorized attempt to search prisoners by name: {}", name);

        }

        return ResponseEntity.ok(prisonerRepository.findByPrisonerName(name));

    }

    @GetMapping("/{prisonerId}")
    public CompletableFuture<ResponseEntity<PrisonerEntity>> getPrisonerById(
            @PathVariable String prisonerId) {
        log.info("Fetching prisoner with ID: {}", prisonerId);
        return authService.getPrisonerProfile(prisonerId)
                .thenApply(ResponseEntity::ok)
                .exceptionally(ex -> {
                    log.error("Error fetching prisoner with ID: {}", prisonerId, ex);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (cause instanceof ResponseStatusException rse) {
                        return ResponseEntity.status(rse.getStatusCode()).build();
                    }
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
                });
    }

    @GetMapping("/cardNumber/{cardNumber}")
    public CompletableFuture<ResponseEntity<PrisonerEntity>> getPrisonerByCardNumber(
            @PathVariable String cardNumber) {
        log.info("Fetching prisoner with card number: {}", cardNumber);
        return authService.getPrisonerByCardNumber(cardNumber)
                .thenApply(ResponseEntity::ok)
                .exceptionally(ex -> {
                    log.error("Error fetching prisoner with card number: {}", cardNumber, ex);
                    if (ex.getCause() instanceof ResponseStatusException rse) {
                        return ResponseEntity.status(rse.getStatusCode()).build();
                    }
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
                });
    }

//    @PostMapping("/{prisonerId}/upload-photo")
//    @PreAuthorize("hasRole('ADMIN')")
//    public CompletableFuture<ResponseEntity<Map<String, String>>> uploadPrisonerPhoto(
//            @PathVariable String prisonerId,
//            @RequestBody Map<String, String> requestBody,
//            HttpServletRequest httpRequest) {
//
//        String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
//        if (adminId == null) {
//            log.warn("Unauthorized attempt to upload photo for prisoner: {}", prisonerId);
//            return CompletableFuture.completedFuture(
//                    ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"))
//            );
//        }
//
//        String imageUrl = requestBody.get("imageUrl");
//        if (imageUrl == null || imageUrl.trim().isEmpty()) {
//            log.warn("Invalid image URL provided for prisoner ID: {}", prisonerId);
//            return CompletableFuture.completedFuture(
//                    ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Image URL is required"))
//            );
//        }
//
//        return firebaseStorageService.uploadImageFromUrl(imageUrl, "prisoner-photos", prisonerId + "_photo.jpg")
//                .thenApply(uploadedUrl -> ResponseEntity.ok(Map.of("photoUrl", uploadedUrl)))
//                .exceptionally(ex -> {
//                    log.error("Error uploading prisoner photo for ID: {}", prisonerId, ex);
//                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                            .body(Map.of("error", "Failed to upload photo: " + ex.getMessage()));
//                });
//    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PrisonerEntity>> getAllPrisoners(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            HttpServletRequest httpRequest) {

        String adminId = authUtil.getCurrentAdminId();
        if (adminId == null) {
            log.warn("Unauthorized attempt to fetch all prisoners");

        }

        Sort sort = Sort.by(sortDir.equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        return ResponseEntity.ok(authService.getAllPrisoners(adminId, pageable));

    }

    @PutMapping("/{prisonerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PrisonerEntity> updatePrisoner(
            @PathVariable String prisonerId,
            @RequestBody @Valid CreatePrisonerRequestDto request,
            HttpServletRequest httpRequest) {

        String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        if (adminId == null) {
            log.warn("Unauthorized attempt to update prisoner: {}", prisonerId);


        }


            PrisonerEntity prisoner = modelMapper.map(request, PrisonerEntity.class);
            prisoner.setPrisonerId(prisonerId);
            prisoner.setUpdatedAt(new Date());

            return ResponseEntity.ok(authService.updatePrisoner(prisonerId, prisoner, adminId));


    }

    @DeleteMapping("/{prisonerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public CompletableFuture<ResponseEntity<Map<String, String>>> deletePrisoner(
            @PathVariable String prisonerId,
            HttpServletRequest httpRequest) {

        String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        if (adminId == null) {
            log.warn("Unauthorized attempt to delete prisoner: {}", prisonerId);
            return CompletableFuture.completedFuture(
                    ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"))
            );
        }

        return authService.deletePrisoner(prisonerId, adminId)
                .thenApply(success -> {
                    if (success) {
                        log.info("Successfully deleted prisoner: {}", prisonerId);
                        return ResponseEntity.ok(Map.of("message", "Prisoner deleted successfully"));
                    } else {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of("error", "Prisoner not found"));
                    }
                })
                .exceptionally(ex -> {
                    log.error("Error deleting prisoner: {}", prisonerId, ex);
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("error", "Failed to delete prisoner"));
                });
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getPrisonerStatistics(
            HttpServletRequest httpRequest) {

        String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        if (adminId == null) {
            log.warn("Unauthorized attempt to fetch prisoner statistics");

        }

        return ResponseEntity.ok(authService.getPrisonerStatistics());

    }

    @PutMapping("/{prisonerId}/card-status")
    @PreAuthorize("hasRole('ADMIN')")
    public CompletableFuture<ResponseEntity<Map<String, String>>> updateCardStatus(
            @PathVariable String prisonerId,
            @RequestBody Map<String, Boolean> request,
            HttpServletRequest httpRequest) {

        String adminId = authUtil.extractAdminIdFromRequest(httpRequest);
        if (adminId == null) {
            log.warn("Unauthorized attempt to update card status for prisoner: {}", prisonerId);
            return CompletableFuture.completedFuture(
                    ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"))
            );
        }

        Boolean cardStatus = request.get("cardStatus");
        if (cardStatus == null) {
            return CompletableFuture.completedFuture(
                    ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "cardStatus is required"))
            );
        }

        return authService.updatePrisonerCardStatus(prisonerId, cardStatus, adminId)
                .thenApply(success -> {
                    if (success) {
                        log.info("Successfully updated card status for prisoner: {}", prisonerId);
                        return ResponseEntity.ok(Map.of("message", "Card status updated successfully"));
                    } else {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(Map.of("error", "Prisoner not found"));
                    }
                })
                .exceptionally(ex -> {
                    log.error("Error updating card status for prisoner: {}", prisonerId, ex);
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("error", "Failed to update card status"));
                });
    }
}
