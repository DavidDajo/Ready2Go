package com.example.ready2gobackend.security;

import com.example.ready2gobackend.exception.ForbiddenException;
import com.example.ready2gobackend.model.enumerations.Role;
import com.example.ready2gobackend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

//Role checks used by the controllers. Replace by Spring Security role rules in the JWT step.
@Component
@RequiredArgsConstructor
public class AccessGuard {

    private final UserService userService;

    public void requireAdmin(Long userId) {
        if(userService.getUserById(userId).getRole() != Role.ADMIN) {
            throw new ForbiddenException("Admin access required");
        }
    }

    public void requireDriverOrAdmin(Long userId) {
        Role role = userService.getUserById(userId).getRole();
        if(role != Role.DRIVER && role != Role.ADMIN) {
            throw new ForbiddenException("Driver access required");
        }
    }
}
