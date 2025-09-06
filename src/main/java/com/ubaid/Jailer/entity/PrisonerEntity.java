package com.ubaid.Jailer.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Entity
@Table(name = "prisoners", indexes = {
        @Index(name = "idx_prisoner_id", columnList = "prisoner_id"),
        @Index(name = "idx_card_number", columnList = "card_number"),
        @Index(name = "idx_prisoner_name", columnList = "prisoner_name"),
        @Index(name = "idx_admission_date", columnList = "admission_date"),
        @Index(name = "idx_created_by", columnList = "created_by")
})
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PrisonerEntity {

    @Id
    @Column(name = "prisoner_id", length = 50)
    private String prisonerId;

    @Column(name = "prisoner_name", nullable = false, length = 100)
    private String prisonerName;

    @Column(name = "father_husband_name", nullable = false, length = 100)
    private String fatherHusbandName;

    @Column(name = "mother_name", length = 100)
    private String motherName;

    @Column(name = "gender", nullable = false, length = 10)
    private String gender;

    @Column(name = "age", nullable = false)
    private Integer age;

    @Column(name = "id_proof", length = 50)
    private String idProof;

    @Column(name = "id_number", length = 50)
    private String idNumber;

    @Column(name = "admission_date", nullable = false, length = 20)
    private String admissionDate;

    @Column(name = "religion", length = 50)
    private String religion;

    @Column(name = "nationality", nullable = false, length = 50)
    private String nationality;

    @Column(name = "state", length = 50)
    private String state;

    @Column(name = "district", length = 50)
    private String district;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "identification_mark", columnDefinition = "TEXT")
    private String identificationMark;

    @Column(name = "prisoner_type", length = 50)
    private String prisonerType;

    @Column(name = "security_type", length = 50)
    private String securityType;

    @Column(name = "entry_type", length = 50)
    private String entryType;

    @Column(name = "call_number1", length = 20)
    private String callNumber1;

    @Column(name = "call_name1", length = 100)
    private String callName1;

    @Column(name = "call_number2", length = 20)
    private String callNumber2;

    @Column(name = "call_name2", length = 100)
    private String callName2;

    @Column(name = "call_number3", length = 20)
    private String callNumber3;

    @Column(name = "call_name3", length = 100)
    private String callName3;

    @Column(name = "card_status")
    private Boolean cardStatus = true;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "created_at")
    private Date createdAt;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "updated_at")
    private Date updatedAt;

    @Column(name = "created_by", length = 50)
    private String createdBy;

    @Column(name = "card_number", unique = true, length = 50)
    private String cardNumber;

    @Column(name = "rfid", length = 100)
    private String rfid;

    @Column(name = "amount")
    private Long amount = 0L;

    @PrePersist
    protected void onCreate() {
        createdAt = new Date();
        updatedAt = new Date();
        if (cardStatus == null) {
            cardStatus = true;
        }
        if (amount == null) {
            amount = 0L;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = new Date();
    }
}