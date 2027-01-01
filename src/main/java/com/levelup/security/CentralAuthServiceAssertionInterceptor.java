package com.levelup.security;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.central-auth.service-assertion", name = "enabled", havingValue = "true")
public class CentralAuthServiceAssertionInterceptor implements ClientHttpRequestInterceptor {
    private static final String AUDIENCE = "central-auth-service";
    private static final String ISSUER = "level-up-backend";
    private final LevelUpServiceAssertionSigner signer;
    private final ServiceAssertionReplayStore replayStore;
    private final Duration lifetime;

    public CentralAuthServiceAssertionInterceptor(
            LevelUpServiceAssertionSigner signer,
            ServiceAssertionReplayStore replayStore,
            @org.springframework.beans.factory.annotation.Value(
                    "${service.assertion.maximum-lifetime:PT15S}") Duration lifetime) {
        this.signer = signer;
        this.replayStore = replayStore;
        this.lifetime = lifetime;
    }

    @Override
    public ClientHttpResponse intercept(
            org.springframework.http.HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution) throws java.io.IOException {
        URI uri = request.getURI();
        HttpMethod method = request.getMethod();
        if (method == null || uri.getRawPath() == null) {
            throw new IllegalStateException("Central Auth request cannot be signed");
        }
        String target = uri.getRawQuery() == null
                ? uri.getRawPath() : uri.getRawPath() + "?" + uri.getRawQuery();
        LevelUpServiceAssertionSigner.SignedServiceAssertion assertion =
                signer.sign(
                        method.name(),
                        target,
                        headerValue(request, "Content-Type"),
                        headerValue(request, "Content-Encoding"),
                        body);
        try {
            if (!replayStore.register(assertion.tokenId(), ISSUER, AUDIENCE, lifetime)) {
                throw new ResourceAccessException("Could not register Central Auth assertion ticket");
            }
        } catch (ReplayProtectionUnavailableException exception) {
            throw new ResourceAccessException(
                    "Central Auth assertion replay protection is unavailable",
                    new java.io.IOException("Redis replay ticket registration failed", exception));
        }
        request.getHeaders().remove("X-Service-Assertion");
        request.getHeaders().set("X-Service-Assertion", assertion.token());
        return execution.execute(request, body);
    }

    private static String headerValue(org.springframework.http.HttpRequest request, String name) {
        String value = request.getHeaders().getFirst(name);
        return value == null ? "" : value;
    }
}
