package com.levelup.controller;

import com.levelup.dto.ProfileDtos.*;
import com.levelup.config.AuthenticatedUser;
import com.levelup.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/profile", "/api/v1/users/me/profile"})
public class ProfileController {
    private final ProfileService profiles;
    public ProfileController(ProfileService profiles) { this.profiles = profiles; }

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal Jwt jwt) {
        return profiles.get(AuthenticatedUser.id(jwt));
    }

    @PutMapping
    public ProfileResponse update(@Valid @RequestBody ProfileRequest request, @AuthenticationPrincipal Jwt jwt) {
        return profiles.update(AuthenticatedUser.id(jwt), request);
    }
}
