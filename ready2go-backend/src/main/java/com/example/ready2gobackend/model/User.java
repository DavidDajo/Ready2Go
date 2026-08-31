package com.example.ready2gobackend.model;

import com.example.ready2gobackend.model.enumerations.Gender;
import com.example.ready2gobackend.model.enumerations.Role;
import com.example.ready2gobackend.model.enumerations.StudentDocStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "app_user")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    @Email
    @NotBlank
    private String email;

    @Column(nullable = false)
    @NotBlank
    private String password;

    private Integer age;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Role role = Role.USER;

    @Column(name = "is_student", nullable = false)
    @Builder.Default
    private boolean isStudent = false;

    @Column(name = "student_doc_url")
    private String studentDocUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "student_doc_status")
    @Builder.Default
    private StudentDocStatus studentDocStatus = StudentDocStatus.NONE;

    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
