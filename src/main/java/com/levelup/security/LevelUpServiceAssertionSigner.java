package com.levelup.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.interfaces.RSAPrivateKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.central-auth.service-assertion", name = "enabled", havingValue = "true")
public class LevelUpServiceAssertionSigner {
    private final String issuer;
    private final String keyId;
    private final RSASSASigner signer;
    private final Duration lifetime;

    public LevelUpServiceAssertionSigner(
            @Value("${app.central-auth.service-assertion.issuer:level-up-backend}") String issuer,
            @Value("${app.central-auth.service-assertion.key-id}") String keyId,
            @Value("${app.central-auth.service-assertion.private-key-base64}") String privateKeyBase64,
            @Value("${service.assertion.maximum-lifetime:PT15S}") Duration lifetime) {
        this.issuer = issuer;
        this.keyId = keyId;
        this.signer = new RSASSASigner(parsePrivateKey(privateKeyBase64));
        this.lifetime = lifetime;
        if (issuer.isBlank() || keyId.isBlank() || lifetime.isNegative() || lifetime.isZero()
                || lifetime.compareTo(Duration.ofSeconds(30)) > 0) {
            throw new IllegalArgumentException("LevelUp service assertion settings are invalid");
        }
    }

    public SignedServiceAssertion sign(
            String method, String target, String contentType, String contentEncoding, byte[] body) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(lifetime);
        String tokenId = UUID.randomUUID().toString();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .audience("central-auth-service")
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expiresAt))
                .jwtID(tokenId)
                .claim("http_method", method)
                .claim("http_target", target)
                .claim("content_type", contentType)
                .claim("content_encoding", contentEncoding)
                .claim("body_sha256", sha256(body))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(keyId).type(JOSEObjectType.JWT).build(),
                claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException exception) {
            throw new IllegalStateException("Could not sign LevelUp service assertion", exception);
        }
        return new SignedServiceAssertion(jwt.serialize(), tokenId, expiresAt);
    }

    private static RSAPrivateKey parsePrivateKey(String encoded) {
        try {
            byte[] keyBytes = Base64.getDecoder().decode(encoded);
            var keySpec = new java.security.spec.PKCS8EncodedKeySpec(keyBytes);
            return (RSAPrivateKey) java.security.KeyFactory.getInstance("RSA").generatePrivate(keySpec);
        } catch (IllegalArgumentException | java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("LevelUp service assertion private key is invalid", exception);
        }
    }

    private static String sha256(byte[] body) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    public record SignedServiceAssertion(String token, String tokenId, Instant expiresAt) {
    }
}
