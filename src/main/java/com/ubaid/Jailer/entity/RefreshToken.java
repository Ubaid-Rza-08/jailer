package com.ubaid.Jailer.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Entity
@Table(name = "refresh_tokens", indexes = {
        @Index(name = "idx_jti", columnList = "jti"),
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_expires_at", columnList = "expires_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {

    @Id
    @Column(name = "jti", length = 50)
    private String jti;

    @Column(name = "user_id", nullable = false, length = 50)
    private String userId;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "expires_at", nullable = false)
    private Date expiresAt;

    @Column(name = "revoked", nullable = false)
    private Boolean revoked = false;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at")
    private Date createdAt;

    @Column(name = "replaced_by", length = 50)
    private String replacedBy;

    @PrePersist
    protected void onCreate() {
        createdAt = new Date();
        if (revoked == null) {
            revoked = false;
        }
    }
}