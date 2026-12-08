package com.example.ready2gobackend.service;

import com.example.ready2gobackend.dto.UserRequest;
import com.example.ready2gobackend.dto.UserResponse;
import com.example.ready2gobackend.dto.UserUpdateRequest;

import java.util.List;

public interface UserService {

    UserResponse createUser(UserRequest request);

    UserResponse getUserById(Long id);

    UserResponse getUserByEmail(String email);

    List<UserResponse> getAllUsers();

    UserResponse updateUser(Long id, UserUpdateRequest request);

    void deleteUser(Long id);

    //True when the user is flagged as student AND has an approved document that
    //has not expired
    boolean hasActiveStudentDiscount(Long userId);
}
