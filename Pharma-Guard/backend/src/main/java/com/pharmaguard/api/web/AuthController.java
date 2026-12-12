package com.pharmaguard.api.web;

import com.pharmaguard.api.dto.AuthDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.service.AuthService;
import com.pharmaguard.api.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AuthDtos.UserView me(@AuthenticationPrincipal AppUser user) {
        return authService.currentUser(user.getUsername());
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public List<AuthDtos.UserView> users() {
        return userService.listUsers();
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.UserView createUser(@Valid @RequestBody AuthDtos.CreateUserRequest request) {
        return userService.createUser(request);
    }
}
