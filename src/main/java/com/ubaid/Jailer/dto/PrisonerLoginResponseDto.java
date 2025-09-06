package com.ubaid.Jailer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PrisonerLoginResponseDto {
    private String token;
    private String prisonerId;
    private String cartNumber; // Note: keeping the typo from original requirement
    private String prisonerName;
    private String photoUrl;
}