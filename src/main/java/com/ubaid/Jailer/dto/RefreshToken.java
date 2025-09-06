package com.ubaid.Jailer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

// RefreshToken.java
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RefreshToken {
    private String id;
    private String userId;
    private Date expiresAt;
    private String jti;
    private Boolean revoked;
    private String replacedBy;
    private Date createdAt;
}

