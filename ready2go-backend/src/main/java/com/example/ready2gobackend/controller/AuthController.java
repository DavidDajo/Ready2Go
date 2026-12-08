package com.example.ready2gobackend.controller;

import com.example.ready2gobackend.dto.UserRequest;
import com.example.ready2gobackend.dto.UserResponse;
import com.example.ready2gobackend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody UserRequest request) {
        return userService.createUser(request);
    }

    // POST /api/auth/login arrives with the JWP step
}