package com.example.ready2gobackend.dto;

import com.example.ready2gobackend.model.enumerations.Gender;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

//Used for "My profile" updates. Every field is optional: only non-null fields are changed.
@Data
public class UserUpdateRequest {

    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @Min(1)
    @Max(120)
    private Integer age;

    private Gender gender;

    private Boolean student;
}
