package com.levelup.service;

import com.levelup.dto.AuthDtos.SignupRequest;
import com.levelup.entity.User;
import com.levelup.exception.ConflictException;
import com.levelup.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository users;
    private final CentralAuthClient centralAuth;
    private final LevelUpAccountProvisioningService accounts;

    public AuthService(UserRepository users, CentralAuthClient centralAuth,
                       LevelUpAccountProvisioningService accounts) {
        this.users = users;
        this.centralAuth = centralAuth;
        this.accounts = accounts;
    }

    public void signup(SignupRequest request) {
        String email = normalizeEmail(request.email());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must be at most 72 UTF-8 bytes");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("This LevelUp account already exists; use the verified account-linking process");
        }

        UUID centralSubject = centralAuth.registerLevelUpIdentity(email, request.password());
        accounts.createNewAccount(request.name().trim(), email, centralSubject);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
