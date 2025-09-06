package com.ubaid.Jailer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PrisonerSearchDto {
    private String name;
    private String cardNumber;
    private String prisonerId;
    private String gender;
    private String state;
    private String district;
    private Boolean cardStatus;
    private String admissionDateFrom;
    private String admissionDateTo;
}
