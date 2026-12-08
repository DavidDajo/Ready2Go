package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.Gender;
import jakarta.validation.constraints.*;
import lombok.Data;

//Used for registration
@Data
public class UserRequest {

    @Email
    @NotBlank
    private String email;

    @NotBlank
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @Min(1)
    @Max(120)
    private Integer age;

    private Gender gender;

    //"I am a student" checkbox at registration (discount still needs an approved document)
    private Boolean student;
}
