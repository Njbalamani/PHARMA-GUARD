package com.pharmaguard.api.service;

import com.pharmaguard.api.common.BusinessRuleException;
import com.pharmaguard.api.dto.AuthDtos;
import com.pharmaguard.api.security.AppUser;
import com.pharmaguard.api.security.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<AuthDtos.UserView> listUsers() {
        return userRepository.findAll(Sort.by("username")).stream()
                .map(AuthDtos.UserView::from)
                .toList();
    }

    @Transactional
    public AuthDtos.UserView createUser(AuthDtos.CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessRuleException("Username is already in use");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("Email is already in use");
        }
        AppUser user = new AppUser();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim());
        user.setRole(request.role());
        user.setEnabled(true);
        AppUser saved = userRepository.save(user);
        auditService.record("USER_CREATED", "AppUser", saved.getId().toString(),
                "Created user " + saved.getUsername() + " with role " + saved.getRole());
        return AuthDtos.UserView.from(saved);
    }
}
