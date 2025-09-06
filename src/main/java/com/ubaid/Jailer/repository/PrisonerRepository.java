package com.ubaid.Jailer.repository;

import com.ubaid.Jailer.entity.PrisonerEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Repository
public interface PrisonerRepository extends JpaRepository<PrisonerEntity, String> {

    Optional<PrisonerEntity> findByPrisonerId(String prisonerId);

    Optional<PrisonerEntity> findByCardNumber(String cardNumber);

    List<PrisonerEntity> findByPrisonerName(String prisonerName);

    @Query("SELECT p FROM PrisonerEntity p WHERE LOWER(p.prisonerName) LIKE LOWER(CONCAT('%', :name, '%'))")
    CompletableFuture<List<PrisonerEntity>> findByPrisonerNameContainingIgnoreCase(@Param("name") String name);

    boolean existsByCardNumber(String cardNumber);

    boolean existsByPrisonerId(String prisonerId);

    @Modifying
    @Transactional
    void deleteByPrisonerId(String prisonerId);

    Page<PrisonerEntity> findAll(Pageable pageable);

    @Query("SELECT p FROM PrisonerEntity p WHERE p.createdBy = :adminId")
    CompletableFuture<List<PrisonerEntity>> findByCreatedBy(@Param("adminId") String adminId);

    long countByCardStatus(Boolean cardStatus);

    long countByGender(String gender);

    @Query("SELECT p FROM PrisonerEntity p WHERE p.cardStatus = true")
    List<PrisonerEntity> findActivePrisoners();

    @Query("SELECT COUNT(p) FROM PrisonerEntity p WHERE p.createdAt BETWEEN :startDate AND :endDate")
    long countPrisonersCreatedBetween(@Param("startDate") Date startDate,
                                      @Param("endDate") Date endDate);

    // Advanced search queries
    @Query("SELECT p FROM PrisonerEntity p WHERE " +
            "(:name IS NULL OR LOWER(p.prisonerName) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
            "(:gender IS NULL OR p.gender = :gender) AND " +
            "(:state IS NULL OR p.state = :state) AND " +
            "(:district IS NULL OR p.district = :district) AND " +
            "(:cardStatus IS NULL OR p.cardStatus = :cardStatus) AND " +
            "(:admissionDateFrom IS NULL OR p.admissionDate >= :admissionDateFrom) AND " +
            "(:admissionDateTo IS NULL OR p.admissionDate <= :admissionDateTo)")
    Page<PrisonerEntity> searchPrisoners(
            @Param("name") String name,
            @Param("gender") String gender,
            @Param("state") String state,
            @Param("district") String district,
            @Param("cardStatus") Boolean cardStatus,
            @Param("admissionDateFrom") String admissionDateFrom,
            @Param("admissionDateTo") String admissionDateTo,
            Pageable pageable
    );

    @Query("SELECT p.state as state, COUNT(p) as count FROM PrisonerEntity p WHERE p.state IS NOT NULL GROUP BY p.state")
    List<Map<String, Object>> getStateWiseCount();

    @Query("SELECT p.prisonerType as type, COUNT(p) as count FROM PrisonerEntity p WHERE p.prisonerType IS NOT NULL GROUP BY p.prisonerType")
    List<Map<String, Object>> getTypeWiseCount();

    @Query("SELECT SUBSTRING(p.admissionDate, 1, 7) as month, COUNT(p) as count FROM PrisonerEntity p GROUP BY SUBSTRING(p.admissionDate, 1, 7) ORDER BY month DESC")
    List<Map<String, Object>> getMonthlyAdmissionStats();

    @Query("SELECT p FROM PrisonerEntity p WHERE p.admissionDate = :admissionDate")
    List<PrisonerEntity> findByAdmissionDate(@Param("admissionDate") String admissionDate);

    @Query("SELECT p FROM PrisonerEntity p WHERE p.nationality = :nationality")
    List<PrisonerEntity> findByNationality(@Param("nationality") String nationality);

    @Query("SELECT p FROM PrisonerEntity p WHERE p.prisonerType = :prisonerType")
    List<PrisonerEntity> findByPrisonerType(@Param("prisonerType") String prisonerType);

    @Query("SELECT p FROM PrisonerEntity p WHERE p.securityType = :securityType")
    List<PrisonerEntity> findBySecurityType(@Param("securityType") String securityType);

    // Update specific fields
    @Modifying
    @Transactional
    @Query("UPDATE PrisonerEntity p SET p.cardStatus = :cardStatus, p.updatedAt = CURRENT_TIMESTAMP WHERE p.prisonerId = :prisonerId")
    int updateCardStatus(@Param("prisonerId") String prisonerId, @Param("cardStatus") Boolean cardStatus);

    @Modifying
    @Transactional
    @Query("UPDATE PrisonerEntity p SET p.photoUrl = :photoUrl, p.updatedAt = CURRENT_TIMESTAMP WHERE p.prisonerId = :prisonerId")
    int updatePhotoUrl(@Param("prisonerId") String prisonerId, @Param("photoUrl") String photoUrl);

    @Modifying
    @Transactional
    @Query("UPDATE PrisonerEntity p SET p.amount = :amount, p.updatedAt = CURRENT_TIMESTAMP WHERE p.prisonerId = :prisonerId")
    int updateAmount(@Param("prisonerId") String prisonerId, @Param("amount") Long amount);

    // Statistics methods
    @Query("SELECT COUNT(p) FROM PrisonerEntity p")
    long getTotalPrisoners();

    @Query("SELECT COUNT(p) FROM PrisonerEntity p WHERE p.cardStatus = true")
    long getActivePrisoners();

    @Query("SELECT COUNT(p) FROM PrisonerEntity p WHERE p.cardStatus = false")
    long getInactivePrisoners();

    @Query("SELECT COUNT(p) FROM PrisonerEntity p WHERE p.gender = 'Male'")
    long getMalePrisoners();

    @Query("SELECT COUNT(p) FROM PrisonerEntity p WHERE p.gender = 'Female'")
    long getFemalePrisoners();
}