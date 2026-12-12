package com.pharmaguard.api.service;

import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.config.JwtService;
import com.pharmaguard.api.dto.AuthDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.security.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            AppUser user = (AppUser) authentication.getPrincipal();
            String token = jwtService.generateToken(user);
            auditService.recordAs(user.getUsername(), user.getRole().name(), "LOGIN_SUCCESS", "Auth", user.getId().toString(),
                    "Successful login");
            return new AuthDtos.AuthResponse(token, "Bearer", jwtService.getExpirationMinutes(),
                    AuthDtos.UserView.from(user));
        } catch (BadCredentialsException ex) {
            auditService.recordAs(request.username(), null, "LOGIN_FAILED", "Auth", null, "Invalid credentials");
            throw new BadCredentialsException("Invalid username or password");
        }
    }

    public AuthDtos.UserView currentUser(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessRuleException("Authenticated user no longer exists"));
        return AuthDtos.UserView.from(user);
    }
}
