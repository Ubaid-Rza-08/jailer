package com.ubaid.Jailer.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
// SignupResponseDto.java
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SignupResponseDto {
    private String userId;
    private String username;
    private String message;
    private String createdBy;
}