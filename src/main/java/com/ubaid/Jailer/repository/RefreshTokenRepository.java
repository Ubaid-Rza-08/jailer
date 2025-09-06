package com.ubaid.Jailer.repository;

import com.ubaid.Jailer.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    Optional<RefreshToken> findByJti(String jti);

    Optional<RefreshToken> findByUserIdAndJti(String userId, String jti);

    @Query("SELECT rt FROM RefreshToken rt WHERE rt.jti = :jti AND rt.userId = :userId AND rt.revoked = false AND rt.expiresAt > :currentDate")
    Optional<RefreshToken> findValidTokenByJtiAndUserId(@Param("jti") String jti,
                                                        @Param("userId") String userId,
                                                        @Param("currentDate") Date currentDate);

    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken rt SET rt.revoked = true, rt.replacedBy = :replacedBy WHERE rt.jti = :jti")
    int revokeToken(@Param("jti") String jti, @Param("replacedBy") String replacedBy);

    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.userId = :userId")
    int revokeAllTokensForUser(@Param("userId") String userId);

    @Modifying
    @Transactional
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < :currentDate")
    int deleteExpiredTokens(@Param("currentDate") Date currentDate);

    boolean existsByJtiAndRevokedFalse(String jti);

    List<RefreshToken> findByUserId(String userId);

    @Query("SELECT rt FROM RefreshToken rt WHERE rt.revoked = false AND rt.expiresAt > :currentDate")
    List<RefreshToken> findActiveTokens(@Param("currentDate") Date currentDate);

    @Query("SELECT COUNT(rt) FROM RefreshToken rt WHERE rt.userId = :userId AND rt.revoked = false")
    int countActiveTokensForUser(@Param("userId") String userId);

    // Custom methods for service layer
    default void saveRefreshToken(String jti, String userId, Date expiresAt) {
        RefreshToken token = RefreshToken.builder()
                .jti(jti)
                .userId(userId)
                .expiresAt(expiresAt)
                .revoked(false)
                .createdAt(new Date())
                .build();
        save(token);
    }

    default boolean isValidRefreshToken(String jti, String userId) {
        Optional<RefreshToken> token = findValidTokenByJtiAndUserId(jti, userId, new Date());
        return token.isPresent();
    }

    default void revokeRefreshToken(String jti, String replacedBy) {
        revokeToken(jti, replacedBy);
    }
}
