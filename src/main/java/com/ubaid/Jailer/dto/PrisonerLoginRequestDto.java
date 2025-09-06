package com.ubaid.Jailer.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PrisonerLoginRequestDto {
    @NotBlank(message = "Card number is required")
    private String cardNumber;

    @NotBlank(message = "Admission date is required")
    private String admissionDate;
}