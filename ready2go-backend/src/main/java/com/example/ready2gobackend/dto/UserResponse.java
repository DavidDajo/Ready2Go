package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.Gender;
import com.example.ready2gobackend.model.enumerations.Role;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String email;
    private Integer age;
    private Gender gender;
    private Role role;
    private boolean student;
    private LocalDate studentValidUntil;
    private boolean studentDiscountActive;
    private LocalDateTime createdAt;
}

