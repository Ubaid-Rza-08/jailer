package com.ubaid.Jailer.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreatePrisonerRequestDto {

    private String prisonerId; // Optional - can be auto-generated

    @NotBlank(message = "Prisoner name is required")
    @Size(max = 100, message = "Prisoner name must not exceed 100 characters")
    private String prisonerName;

    @NotBlank(message = "Father/Husband name is required")
    @Size(max = 100, message = "Father/Husband name must not exceed 100 characters")
    private String fatherHusbandName;

    @Size(max = 100, message = "Mother name must not exceed 100 characters")
    private String motherName;

    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female|Other)$", message = "Gender must be Male, Female, or Other")
    private String gender;

    @NotNull(message = "Age is required")
    @Min(value = 1, message = "Age must be at least 1")
    @Max(value = 150, message = "Age must be less than 150")
    private Integer age;

    @Size(max = 50, message = "ID proof must not exceed 50 characters")
    private String idProof;

    @Size(max = 50, message = "ID number must not exceed 50 characters")
    private String idNumber;

    @NotBlank(message = "Admission date is required")
    @Size(max = 20, message = "Admission date format is invalid")
    private String admissionDate;

    @Size(max = 50, message = "Religion must not exceed 50 characters")
    private String religion;

    @NotBlank(message = "Nationality is required")
    @Size(max = 50, message = "Nationality must not exceed 50 characters")
    private String nationality;

    @Size(max = 50, message = "State must not exceed 50 characters")
    private String state;

    @Size(max = 50, message = "District must not exceed 50 characters")
    private String district;

    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @Size(max = 200, message = "Identification mark must not exceed 200 characters")
    private String identificationMark;

    @Size(max = 50, message = "Prisoner type must not exceed 50 characters")
    private String prisonerType;

    @Size(max = 50, message = "Security type must not exceed 50 characters")
    private String securityType;

    @Size(max = 50, message = "Entry type must not exceed 50 characters")
    private String entryType;

    @Pattern(regexp = "^[+]?[1-9]\\d{1,14}$", message = "Please provide a valid phone number for call number 1")
    private String callNumber1;

    @Size(max = 100, message = "Call name 1 must not exceed 100 characters")
    private String callName1;

    @Pattern(regexp = "^[+]?[1-9]\\d{1,14}$", message = "Please provide a valid phone number for call number 2")
    private String callNumber2;

    @Size(max = 100, message = "Call name 2 must not exceed 100 characters")
    private String callName2;

    @Pattern(regexp = "^[+]?[1-9]\\d{1,14}$", message = "Please provide a valid phone number for call number 3")
    private String callNumber3;

    @Size(max = 100, message = "Call name 3 must not exceed 100 characters")
    private String callName3;

    private Boolean cardStatus = true; // Default to active

    @Size(max = 500, message = "Photo URL must not exceed 500 characters")
    private String photoUrl;

    private String cardNumber; // Optional - can be auto-generated

    @Size(max = 100, message = "RFID must not exceed 100 characters")
    private String rfid;

    @Min(value = 0, message = "Amount cannot be negative")
    private Long amount = 0L;
}
