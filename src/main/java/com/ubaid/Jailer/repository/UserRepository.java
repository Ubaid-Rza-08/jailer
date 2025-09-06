package com.ubaid.Jailer.repository;

import com.ubaid.Jailer.entity.Roles;
import com.ubaid.Jailer.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;


@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByPhoneNumber(String phoneNumber);

    boolean existsByUsername(String username);

    boolean existsByPhoneNumber(String phoneNumber);

    // Count admins only (since only ADMIN role exists for users)
    @Query("SELECT COUNT(DISTINCT u) FROM UserEntity u JOIN u.roles r WHERE r = 'ADMIN'")
    long countByRolesContaining(@Param("role") Roles role);

    @Query("SELECT u FROM UserEntity u WHERE u.enabled = true")
    CompletableFuture<List<UserEntity>> findAllActiveUsers();

    @Query("SELECT u FROM UserEntity u WHERE u.createdBy = :createdBy")
    List<UserEntity> findByCreatedBy(@Param("createdBy") String createdBy);

    @Query("SELECT u FROM UserEntity u WHERE u.createdAt BETWEEN :startDate AND :endDate")
    List<UserEntity> findByCreatedAtBetween(@Param("startDate") Date startDate,
                                            @Param("endDate") Date endDate);

    // Only ADMIN users exist
    @Query("SELECT u FROM UserEntity u WHERE u.enabled = true")
    Page<UserEntity> findActiveAdmins(Pageable pageable);

    @Query("SELECT COUNT(u) FROM UserEntity u WHERE u.enabled = true")
    long countActiveUsers();

    @Query("SELECT u FROM UserEntity u WHERE LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))")
    List<UserEntity> searchUsers(@Param("search") String search);

    // Count total admins (since all users are admins)
    @Query("SELECT COUNT(u) FROM UserEntity u")
    long countAdmins();

    // Find by System created (first admin)
    @Query("SELECT u FROM UserEntity u WHERE u.createdBy = 'System'")
    List<UserEntity> findSystemCreatedUsers();

    @Query("SELECT COUNT(u) FROM UserEntity u WHERE :role MEMBER OF u.roles")
    long countByRolesContains(@Param("role") Roles role);
}