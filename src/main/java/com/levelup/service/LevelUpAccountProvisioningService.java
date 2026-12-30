package com.levelup.service;

import com.levelup.entity.User;
import com.levelup.exception.ConflictException;
import com.levelup.repository.UserRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LevelUpAccountProvisioningService {
    private final UserRepository users;
    private final ProfileService profiles;

    public LevelUpAccountProvisioningService(UserRepository users, ProfileService profiles) {
        this.users = users;
        this.profiles = profiles;
    }

    @Transactional
    public User createNewAccount(String name, String normalizedEmail, UUID centralSubject) {
        if (users.existsByEmail(normalizedEmail)) {
            throw new ConflictException("This LevelUp account already exists; use the verified account-linking process");
        }
        if (!users.findAllByCentralSubject(centralSubject).isEmpty()) {
            throw new ConflictException("This Central Auth identity is already linked to a LevelUp account");
        }

        User user = new User(name, normalizedEmail);
        user.setCentralSubject(centralSubject);
        user = users.save(user);
        profiles.initializeForSignup(user);
        return user;
    }
}
