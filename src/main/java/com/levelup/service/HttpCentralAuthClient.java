package com.levelup.service;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpCentralAuthClient implements CentralAuthClient {
    private static final String APPLICATION_CODE = "LEVELUP";
    private static final String REQUIRED_ROLE = "LEVELUP_USER";

    private final RestClient client;

    public HttpCentralAuthClient(RestClient centralAuthRestClient) {
        this.client = centralAuthRestClient;
    }

    @Override
    public UUID registerLevelUpIdentity(String normalizedEmail, String password) {
        try {
            client.post()
                    .uri("/api/v1/auth/signup")
                    .body(new SignupPayload(normalizedEmail, password, APPLICATION_CODE))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new CentralAuthUnavailableException();
                    })
                    .toBodilessEntity();

            TokenPayload token = client.post()
                    .uri("/api/v1/auth/login")
                    .body(new LoginPayload(normalizedEmail, password, APPLICATION_CODE))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new CentralAuthUnavailableException();
                    })
                    .body(TokenPayload.class);

            if (token == null || token.userId() == null
                    || !APPLICATION_CODE.equals(token.application())
                    || token.roles() == null || !token.roles().contains(REQUIRED_ROLE)
                    || token.accessToken() == null || token.accessToken().isBlank()) {
                throw new CentralAuthUnavailableException();
            }
            return token.userId();
        } catch (RestClientException exception) {
            throw new CentralAuthUnavailableException();
        }
    }

    record SignupPayload(String email, String password, String applicationCode) {}
    record LoginPayload(String email, String password, String applicationCode) {}
    record TokenPayload(String accessToken, String tokenType, long expiresIn, UUID userId,
                        String application, List<String> roles, List<String> scopes) {}
}
