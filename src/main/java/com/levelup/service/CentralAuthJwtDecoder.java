package com.levelup.service;

import com.levelup.entity.User;
import com.levelup.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

public class CentralAuthJwtDecoder implements JwtDecoder {
    private final JwtDecoder verifier;
    private final UserRepository users;

    public CentralAuthJwtDecoder(JwtDecoder verifier, UserRepository users) {
        this.verifier = verifier;
        this.users = users;
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        Jwt centralJwt = verifier.decode(token);
        String subject = centralJwt.getSubject();
        if (subject == null) throw new BadJwtException("Central subject is missing");

        UUID centralSubject;
        try {
            centralSubject = UUID.fromString(subject);
        } catch (IllegalArgumentException exception) {
            throw new BadJwtException("Central subject is invalid");
        }
        if (!centralSubject.toString().equals(subject)) {
            throw new BadJwtException("Central subject is invalid");
        }

        List<User> mappings = users.findAllByCentralSubject(centralSubject);
        if (mappings.size() != 1 || !mappings.get(0).isEnabled()) {
            throw new BadJwtException("Central subject has no enabled LevelUp account mapping");
        }

        User user = mappings.get(0);
        Map<String, Object> claims = new java.util.HashMap<>(centralJwt.getClaims());
        claims.put("central_subject", centralSubject.toString());
        claims.put("local_user_id", user.getId().toString());
        return Jwt.withTokenValue(centralJwt.getTokenValue())
                .headers(headers -> headers.putAll(centralJwt.getHeaders()))
                .claims(mappedClaims -> mappedClaims.putAll(claims))
                .subject(user.getId().toString())
                .build();
    }
}
