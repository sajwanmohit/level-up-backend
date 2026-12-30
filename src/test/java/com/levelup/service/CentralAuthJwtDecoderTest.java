package com.levelup.service;

import com.levelup.entity.User;
import com.levelup.repository.UserRepository;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CentralAuthJwtDecoderTest {
    private static final String ISSUER = "https://auth.example.test";
    private static final UUID CENTRAL_SUBJECT =
            UUID.fromString("f7c68387-c275-4cf7-9767-e547d11132a5");
    private static final UUID LOCAL_USER_ID =
            UUID.fromString("995bd21b-5df4-4091-b0bf-d0bc52bc8dcb");
    private static RSAKey signingKey;
    private static HttpServer jwksServer;
    private static UserRepository users;
    private static JwtDecoder decoder;
    private static User mappedUser;

    @BeforeAll
    static void startJwksServer() throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("levelup-test-key").generate();
        String jwks = new JWKSet(signingKey.toPublicJWK()).toString();
        jwksServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        jwksServer.createContext("/jwks", exchange -> {
            byte[] body = jwks.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        jwksServer.start();

        users = mock(UserRepository.class);
        mappedUser = mock(User.class);
        when(mappedUser.getId()).thenReturn(LOCAL_USER_ID);
        when(mappedUser.isEnabled()).thenReturn(true);
        when(users.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of(mappedUser));
        decoder = new JwtConfig().jwtDecoder(
                users,
                "http://localhost:" + jwksServer.getAddress().getPort() + "/jwks",
                ISSUER,
                "LEVELUP,levelup-web");
    }

    @org.junit.jupiter.api.BeforeEach
    void restoreValidMapping() {
        when(mappedUser.isEnabled()).thenReturn(true);
        when(users.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of(mappedUser));
        clearInvocations(users);
    }

    @AfterAll
    static void stopJwksServer() {
        jwksServer.stop(0);
    }

    @Test
    void validatesRs256AndMapsCentralSubjectBackToLocalUuid() throws Exception {
        Jwt jwt = decoder.decode(token(ISSUER, List.of("LEVELUP"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300)));

        assertEquals(LOCAL_USER_ID.toString(), jwt.getSubject());
        assertEquals(CENTRAL_SUBJECT.toString(), jwt.getClaimAsString("central_subject"));
        assertEquals(List.of("LEVELUP_USER"), jwt.getClaimAsStringList("roles"));
        verify(users).findAllByCentralSubject(CENTRAL_SUBJECT);
    }

    @Test
    void acceptsLevelUpSsoAudience() throws Exception {
        assertEquals("levelup-web", decoder.decode(token(ISSUER, List.of("levelup-web"),
                "LEVELUP", List.of("LEVELUP_USER"), Instant.now().plusSeconds(300)))
                .getAudience().getFirst());
    }

    @Test
    void rejectsWrongIssuerAudienceAndApplication() throws Exception {
        assertThrows(JwtException.class, () -> decoder.decode(token(
                "https://other.example.test", List.of("LEVELUP"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("other-app"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "PORTFOLIO",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
    }

    @Test
    void rejectsExpiredMissingExpiryMultiAudienceAndNonRs256Tokens() throws Exception {
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().minusSeconds(30))));
        assertThrows(JwtException.class, () -> decoder.decode(tokenWithoutExpiry()));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP", "levelup-web"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
        assertThrows(JwtException.class, () -> decoder.decode(hs256Token()));
    }

    @Test
    void rejectsInvalidRolesAndMissingOrAmbiguousMappings() throws Exception {
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP", List.of(7),
                Instant.now().plusSeconds(300))));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP", List.of("PORTFOLIO_ADMIN"),
                Instant.now().plusSeconds(300))));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP", List.of(),
                Instant.now().plusSeconds(300))));

        when(users.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of());
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
        when(users.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of(mappedUser, mappedUser));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
    }

    @Test
    void rejectsDisabledLocalUserEvenWhileTokenIsValid() throws Exception {
        when(users.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of(mappedUser));
        when(mappedUser.isEnabled()).thenReturn(false);
        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, List.of("LEVELUP"), "LEVELUP",
                List.of("LEVELUP_USER"), Instant.now().plusSeconds(300))));
        when(mappedUser.isEnabled()).thenReturn(true);
    }

    private static String token(String issuer, List<String> audiences, String application,
                                List<?> roles, Instant expiresAt) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(CENTRAL_SUBJECT.toString())
                .audience(audiences)
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(expiresAt))
                .claim("application", application)
                .claim("roles", roles)
                .build();
        return sign(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(signingKey.getKeyID()).build(), claims);
    }

    private static String tokenWithoutExpiry() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(CENTRAL_SUBJECT.toString())
                .audience(List.of("LEVELUP"))
                .issueTime(Date.from(Instant.now()))
                .claim("application", "LEVELUP")
                .claim("roles", List.of("LEVELUP_USER"))
                .build();
        return sign(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(signingKey.getKeyID()).build(), claims);
    }

    private static String hs256Token() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(CENTRAL_SUBJECT.toString())
                .audience(List.of("LEVELUP"))
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                .claim("application", "LEVELUP")
                .claim("roles", List.of("LEVELUP_USER"))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).build(), claims);
        jwt.sign(new com.nimbusds.jose.crypto.MACSigner("test-secret-at-least-32-bytes-long"));
        return jwt.serialize();
    }

    private static String sign(JWSHeader header, JWTClaimsSet claims) throws Exception {
        SignedJWT jwt = new SignedJWT(header, claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }
}
