package com.levelup.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;

class CentralAuthServiceAssertionInterceptorTest {
    private static final String ISSUER = "level-up-backend";
    private static final String AUDIENCE = "central-auth-service";
    private static final Duration LIFETIME = Duration.ofSeconds(15);
    private static final byte[] BODY = "{\"email\":\"member@example.test\"}"
            .getBytes(StandardCharsets.UTF_8);

    private KeyPair keyPair;
    private ServiceAssertionReplayStore replayStore;
    private CentralAuthServiceAssertionInterceptor interceptor;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        replayStore = mock(ServiceAssertionReplayStore.class);
        interceptor = new CentralAuthServiceAssertionInterceptor(
                new LevelUpServiceAssertionSigner(
                        ISSUER,
                        "levelup-test-key",
                        Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded()),
                        LIFETIME),
                replayStore,
                LIFETIME);
    }

    @Test
    void signsRequestBoundAssertionAndReplacesUntrustedHeader() throws Exception {
        when(replayStore.register(any(), eq(ISSUER), eq(AUDIENCE), eq(LIFETIME))).thenReturn(true);
        MockClientHttpRequest request = new MockClientHttpRequest(
                HttpMethod.POST, URI.create("https://central-auth.example.test/api/v1/auth/signup?source=levelup"));
        request.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        request.getHeaders().set("X-Service-Assertion", "client-supplied-value");

        interceptor.intercept(request, BODY, (forwardedRequest, forwardedBody) -> {
            try {
                assertEquals(BODY.length, forwardedBody.length);
                String token = forwardedRequest.getHeaders().getFirst("X-Service-Assertion");
                assertNotNull(token);
                assertTrue(!"client-supplied-value".equals(token));

                SignedJWT assertion = SignedJWT.parse(token);
                assertEquals(JWSAlgorithm.RS256, assertion.getHeader().getAlgorithm());
                assertEquals(JOSEObjectType.JWT, assertion.getHeader().getType());
                assertEquals("levelup-test-key", assertion.getHeader().getKeyID());
                assertTrue(assertion.verify(new RSASSAVerifier(
                        (java.security.interfaces.RSAPublicKey) keyPair.getPublic())));
                var claims = assertion.getJWTClaimsSet();
                assertEquals(ISSUER, claims.getIssuer());
                assertEquals(java.util.List.of(AUDIENCE), claims.getAudience());
                assertEquals("POST", claims.getStringClaim("http_method"));
                assertEquals("/api/v1/auth/signup?source=levelup", claims.getStringClaim("http_target"));
                assertEquals(MediaType.APPLICATION_JSON_VALUE, claims.getStringClaim("content_type"));
                assertEquals("", claims.getStringClaim("content_encoding"));
                assertEquals(HexFormat.of().formatHex(
                        MessageDigest.getInstance("SHA-256").digest(BODY)),
                        claims.getStringClaim("body_sha256"));
                verify(replayStore).register(
                        claims.getJWTID(), ISSUER, AUDIENCE, LIFETIME);
                return new MockClientHttpResponse(new byte[0], HttpStatus.OK);
            } catch (Exception exception) {
                throw new AssertionError(exception);
            }
        });
    }

    @Test
    void refusesToForwardWhenReplayTicketRegistrationFails() throws Exception {
        when(replayStore.register(any(), eq(ISSUER), eq(AUDIENCE), eq(LIFETIME))).thenReturn(false);
        MockClientHttpRequest request = new MockClientHttpRequest(
                HttpMethod.POST, URI.create("https://central-auth.example.test/api/v1/auth/login"));
        request.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        assertThrows(ResourceAccessException.class, () ->
                interceptor.intercept(request, BODY, (forwardedRequest, forwardedBody) -> {
                    throw new AssertionError("Request must not be forwarded without a replay ticket");
                }));
    }
}
