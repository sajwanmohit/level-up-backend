package com.levelup.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class CentralAuthClientConfig {
    @Bean
    RestClient centralAuthRestClient(
            RestClient.Builder builder,
            @Value("${app.central-auth.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }
}
