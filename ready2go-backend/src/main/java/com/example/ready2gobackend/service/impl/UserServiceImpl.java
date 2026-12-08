package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.dto.UserRequest;
import com.example.ready2gobackend.dto.UserResponse;
import com.example.ready2gobackend.dto.UserUpdateRequest;
import com.example.ready2gobackend.exception.BadRequestException;
import com.example.ready2gobackend.exception.ResourceNotFoundException;
import com.example.ready2gobackend.model.User;
import com.example.ready2gobackend.model.enumerations.Role;
import com.example.ready2gobackend.repository.UserRepository;
import com.example.ready2gobackend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse createUser(UserRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email already in use: " + email);
        }

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .age(request.getAge())
                .gender(request.getGender())
                .role(Role.USER)
                .student(Boolean.TRUE.equals(request.getStudent()))
                .build();
        return toResponse(userRepository.save(user));
    }

    @Override
    public UserResponse getUserById(Long id) {
        return toResponse(findOrThrow(id));
    }


    @Override
    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return toResponse(user);
    }

    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }


    @Override
    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = findOrThrow(id);

        if(request.getAge() != null) {
            user.setAge(request.getAge());
        }
        if(request.getGender() != null) {
            user.setGender(request.getGender());
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        if(request.getStudent() != null) {
            user.setStudent(request.getStudent());
            if (!request.getStudent()) {
                // Un-flagging as student also drops any existing discount validity
                user.setStudentValidUntil(null);
            }
        }

        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }

    @Override
    public boolean hasActiveStudentDiscount(Long userId) {
        return isDiscountActive(findOrThrow(userId));
    }


    // ---------- HELPER METHODS -----------------

    private User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static boolean isDiscountActive(User user) {
        return user.isStudent()
                && user.getStudentValidUntil() != null
                && !user.getStudentValidUntil().isBefore(LocalDate.now());
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .age(user.getAge())
                .gender(user.getGender())
                .role(user.getRole())
                .student(user.isStudent())
                .studentValidUntil(user.getStudentValidUntil())
                .studentDiscountActive(isDiscountActive(user))
                .createdAt(user.getCreatedAt())
                .build();
    }
}
