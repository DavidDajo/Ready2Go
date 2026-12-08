package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.UserResponse;
import com.example.ready2gobackend.dto.UserUpdateRequest;
import com.example.ready2gobackend.security.AccessGuard;
import com.example.ready2gobackend.security.CurrentUserId;
import com.example.ready2gobackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AccessGuard accessGuard;

    // ------ my profile -----
    @GetMapping("/me")
    public UserResponse getMyProfile(@CurrentUserId Long userId) {
        return userService.getUserById(userId);
    }

    @PutMapping("/me")
    public UserResponse updateMyProfile(@CurrentUserId Long userId, @Valid @RequestBody UserUpdateRequest request) {
        return userService.updateUser(userId, request);
    }

    // -------- admin ------

    @GetMapping
    public List<UserResponse> getAllUsers(@CurrentUserId Long userId) {
        accessGuard.requireAdmin(userId);
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@CurrentUserId Long userId, @PathVariable("id") Long id) {
        accessGuard.requireAdmin(userId);
        return userService.getUserById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(@CurrentUserId Long userId, @PathVariable("id") Long id) {
        accessGuard.requireAdmin(userId);
        userService.deleteUser(id);
    }
}
