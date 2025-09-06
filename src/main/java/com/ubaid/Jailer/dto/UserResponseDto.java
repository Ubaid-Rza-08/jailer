package com.ubaid.Jailer.dto;

import com.ubaid.Jailer.entity.Roles;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserResponseDto {
    private String id;
    private String username;
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private String profilePhotoUrl;
    private List<Roles> roles; // Will only contain ADMIN
    private boolean enabled;
    private String createdBy;
    private Date createdAt;
    private Date updatedAt;
}
