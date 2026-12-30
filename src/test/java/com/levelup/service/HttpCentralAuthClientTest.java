package com.levelup.service;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class HttpCentralAuthClientTest {
    @Test
    void signupUsesFixedLevelUpApplicationAndGetsIdentityFromCentralAuth() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://central-auth.example.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        UUID centralUserId = UUID.fromString("f7c68387-c275-4cf7-9767-e547d11132a5");
        server.expect(requestTo("https://central-auth.example.test/api/v1/auth/signup"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"email":"member@example.test","password":"securePassword123",
                         "applicationCode":"LEVELUP"}
                        """))
                .andExpect(jsonPath("$.roles").doesNotExist())
                .andRespond(withStatus(org.springframework.http.HttpStatus.ACCEPTED));
        server.expect(requestTo("https://central-auth.example.test/api/v1/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"email":"member@example.test","password":"securePassword123",
                         "applicationCode":"LEVELUP"}
                        """))
                .andRespond(withSuccess("""
                        {"accessToken":"server-side-token","tokenType":"Bearer","expiresIn":600,
                         "userId":"%s","application":"LEVELUP","roles":["LEVELUP_USER"],"scopes":[]}
                        """.formatted(centralUserId), MediaType.APPLICATION_JSON));

        UUID result = new HttpCentralAuthClient(builder.build())
                .registerLevelUpIdentity("member@example.test", "securePassword123");

        assertEquals(centralUserId, result);
        server.verify();
    }

    @Test
    void doesNotAcceptAResponseWithoutTheRequiredApplicationRole() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://central-auth.example.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://central-auth.example.test/api/v1/auth/signup"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.ACCEPTED));
        server.expect(requestTo("https://central-auth.example.test/api/v1/auth/login"))
                .andRespond(withSuccess("""
                        {"accessToken":"server-side-token","tokenType":"Bearer","expiresIn":600,
                         "userId":"f7c68387-c275-4cf7-9767-e547d11132a5",
                         "application":"LEVELUP","roles":["LEVELUP_CATALOG_MANAGER"],"scopes":[]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(CentralAuthUnavailableException.class, () ->
                new HttpCentralAuthClient(builder.build())
                        .registerLevelUpIdentity("member@example.test", "securePassword123"));
        server.verify();
    }
}
