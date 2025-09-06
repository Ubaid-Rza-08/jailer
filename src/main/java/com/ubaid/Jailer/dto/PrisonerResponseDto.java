package com.ubaid.Jailer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PrisonerResponseDto {
    private String prisonerId;
    private String prisonerName;
    private String fatherHusbandName;
    private String motherName;
    private String gender;
    private Integer age;
    private String admissionDate;
    private String nationality;
    private String state;
    private String district;
    private Boolean cardStatus;
    private String photoUrl;
    private String cardNumber;
    private Long amount;
    private Date createdAt;
    private Date updatedAt;
    private String createdBy;
}
