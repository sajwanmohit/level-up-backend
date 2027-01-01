package com.levelup.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ServiceAssertionVerifierTest {
    private static final String ISSUER = "api-gateway";
    private static final String AUDIENCE = "level-up-backend";
    private static final String TARGET = "/api/v1/workouts?limit=2";
    private static final byte[] BODY = "{\"name\":\"session\"}".getBytes(StandardCharsets.UTF_8);
    private KeyPair keyPair;
    private MemoryReplayStore replayStore;
    private ServiceAssertionVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        replayStore = new MemoryReplayStore();
        verifier = new ServiceAssertionVerifier(AUDIENCE, ISSUER,
                "test-key=" + Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()),
                Duration.ofSeconds(15), Duration.ofSeconds(2), replayStore);
    }

    @Test
    void acceptsARequestBoundAssertionOnceAndRejectsMutation() throws Exception {
        String id = UUID.randomUUID().toString();
        replayStore.register(id, ISSUER, AUDIENCE, Duration.ofSeconds(15));
        String token = token(id, keyPair);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/v1/workouts");
        request.setQueryString("limit=2");
        request.setContentType("application/json");

        assertTrue(verifier.verify(token, request, BODY));
        assertFalse(verifier.verify(token, request, BODY));
        replayStore.register(id, ISSUER, AUDIENCE, Duration.ofSeconds(15));
        assertFalse(verifier.verify(token, request, "tampered".getBytes(StandardCharsets.UTF_8)));
        request.setMethod("PUT");
        assertFalse(verifier.verify(token, request, BODY));
    }

    @Test
    void rejectsDirectApiRequestsWithoutAServiceAssertion() throws Exception {
        ServiceAssertionFilter filter = new ServiceAssertionFilter(
                org.mockito.Mockito.mock(org.springframework.beans.factory.ObjectProvider.class), true, 1024);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/workouts");
        MockHttpServletResponse response = new MockHttpServletResponse();
        java.util.concurrent.atomic.AtomicBoolean reachedController = new java.util.concurrent.atomic.AtomicBoolean();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                reachedController.set(true));

        org.junit.jupiter.api.Assertions.assertEquals(401, response.getStatus());
        assertFalse(reachedController.get());
    }

    private static String token(String id, KeyPair keys) throws Exception {
        Instant now = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer(ISSUER).audience(AUDIENCE)
                .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(15))).jwtID(id)
                .claim("http_method", "POST").claim("http_target", TARGET)
                .claim("content_type", "application/json").claim("content_encoding", "")
                .claim("body_sha256", java.util.HexFormat.of().formatHex(
                        java.security.MessageDigest.getInstance("SHA-256").digest(BODY))).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID("test-key").type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new RSASSASigner((java.security.interfaces.RSAPrivateKey) keys.getPrivate()));
        return jwt.serialize();
    }

    private static final class MemoryReplayStore implements ServiceAssertionReplayStore {
        private final Set<String> pending = new HashSet<>();
        @Override public boolean register(String id, String issuer, String audience, Duration ttl) {
            return pending.add(id + "|" + issuer + "|" + audience);
        }
        @Override public boolean consume(String id, String issuer, String audience) {
            return pending.remove(id + "|" + issuer + "|" + audience);
        }
    }
}
