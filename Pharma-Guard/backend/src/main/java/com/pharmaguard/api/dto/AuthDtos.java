package com.pharmaguard.api.dto;

import com.pharmaguard.api.domain.Role;
import com.pharmaguard.api.security.AppUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {
    }

    public record UserView(
            UUID id,
            String username,
            String fullName,
            String email,
            String role,
            boolean enabled,
            Instant createdAt
    ) {
        public static UserView from(AppUser user) {
            return new UserView(
                    user.getId(),
                    user.getUsername(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getRole().name(),
                    user.isEnabled(),
                    user.getCreatedAt()
            );
        }
    }

    public record AuthResponse(
            String token,
            String tokenType,
            long expiresInMinutes,
            UserView user
    ) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 80) String username,
            @NotBlank @Size(min = 10, max = 120) String password,
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotNull Role role
    ) {
    }
}
