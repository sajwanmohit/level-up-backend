package com.levelup.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ServiceAssertionVerifier {
    private final String audience;
    private final String issuer;
    private final Map<String, RSAPublicKey> trustedKeys;
    private final Duration maximumLifetime;
    private final Duration clockSkew;
    private final ServiceAssertionReplayStore replayStore;

    public ServiceAssertionVerifier(
            @Value("${service.assertion.audience:level-up-backend}") String audience,
            @Value("${service.assertion.gateway-issuer:api-gateway}") String issuer,
            @Value("${service.assertion.gateway-public-keys:}") String encodedKeys,
            @Value("${service.assertion.maximum-lifetime:PT15S}") Duration maximumLifetime,
            @Value("${service.assertion.clock-skew:PT2S}") Duration clockSkew,
            ServiceAssertionReplayStore replayStore) {
        this.audience = audience;
        this.issuer = issuer;
        this.trustedKeys = parseKeys(encodedKeys);
        this.maximumLifetime = maximumLifetime;
        this.clockSkew = clockSkew;
        this.replayStore = replayStore;
        if (maximumLifetime.isNegative() || maximumLifetime.isZero()
                || maximumLifetime.compareTo(Duration.ofSeconds(30)) > 0
                || clockSkew.isNegative() || clockSkew.compareTo(Duration.ofSeconds(5)) > 0) {
            throw new IllegalArgumentException("Service assertion time settings are invalid");
        }
    }

    public boolean verify(String token, HttpServletRequest request, byte[] body) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.RS256.equals(jwt.getHeader().getAlgorithm())
                    || !"JWT".equals(jwt.getHeader().getType() == null
                            ? null : jwt.getHeader().getType().getType())
                    || !issuer.equals(jwt.getJWTClaimsSet().getIssuer())) {
                return false;
            }
            RSAPublicKey publicKey = trustedKeys.get(jwt.getHeader().getKeyID());
            if (publicKey == null || !jwt.verify(new RSASSAVerifier(publicKey))) {
                return false;
            }

            var claims = jwt.getJWTClaimsSet();
            Instant now = Instant.now();
            Date issuedAt = claims.getIssueTime();
            Date expiresAt = claims.getExpirationTime();
            String tokenId = claims.getJWTID();
            if (claims.getAudience().size() != 1
                    || !audience.equals(claims.getAudience().getFirst())
                    || issuedAt == null || expiresAt == null || tokenId == null
                    || !isCanonicalUuid(tokenId)) {
                return false;
            }

            Instant issued = issuedAt.toInstant();
            Instant expires = expiresAt.toInstant();
            if (issued.isAfter(now.plus(clockSkew))
                    || !expires.isAfter(now)
                    || expires.isAfter(issued.plus(maximumLifetime))
                    || issued.isBefore(now.minus(maximumLifetime).minus(clockSkew))) {
                return false;
            }
            String target = requestTarget(request);
            if (!request.getMethod().equals(claims.getStringClaim("http_method"))
                    || !target.equals(claims.getStringClaim("http_target"))
                    || !headerValue(request, "Content-Type").equals(claims.getStringClaim("content_type"))
                    || !headerValue(request, "Content-Encoding").equals(claims.getStringClaim("content_encoding"))
                    || !MessageDigest.isEqual(
                            sha256(body).getBytes(StandardCharsets.US_ASCII),
                            claimBytes(claims.getStringClaim("body_sha256")))) {
                return false;
            }
            return replayStore.consume(tokenId, issuer, audience);
        } catch (java.text.ParseException | com.nimbusds.jose.JOSEException exception) {
            return false;
        }
    }

    private static Map<String, RSAPublicKey> parseKeys(String encodedKeys) {
        if (encodedKeys.isBlank()) return Map.of();
        return Arrays.stream(encodedKeys.split(","))
                .map(String::trim)
                .filter(entry -> !entry.isEmpty())
                .map(ServiceAssertionVerifier::parseKey)
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private static Map.Entry<String, RSAPublicKey> parseKey(String entry) {
        int separator = entry.indexOf('=');
        if (separator < 1 || separator == entry.length() - 1) {
            throw new IllegalArgumentException("Service assertion public key entry is invalid");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(entry.substring(separator + 1).trim());
            RSAPublicKey key = (RSAPublicKey) KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(bytes));
            return Map.entry(entry.substring(0, separator).trim(), key);
        } catch (IllegalArgumentException | java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("Service assertion public key is invalid", exception);
        }
    }

    private static String requestTarget(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
    }

    private static String headerValue(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        return value == null ? "" : value;
    }

    private static byte[] claimBytes(String value) {
        return value == null ? new byte[0] : value.getBytes(StandardCharsets.US_ASCII);
    }

    private static String sha256(byte[] body) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static boolean isCanonicalUuid(String value) {
        try {
            return UUID.fromString(value).toString().equals(value);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
