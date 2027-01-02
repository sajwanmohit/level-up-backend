package com.levelup.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.levelup.security.CentralAuthServiceAssertionInterceptor;
import org.springframework.web.client.RestClient;

@Configuration
public class CentralAuthClientConfig {
    @Bean
    RestClient centralAuthRestClient(
            RestClient.Builder builder,
            @Value("${app.central-auth.base-url}") String baseUrl,
            @Value("${app.central-auth.service-assertion.enabled:false}") boolean assertionEnabled,
            ObjectProvider<CentralAuthServiceAssertionInterceptor> assertionInterceptor) {
        RestClient.Builder client = builder.baseUrl(baseUrl);
        if (assertionEnabled) {
            CentralAuthServiceAssertionInterceptor interceptor = assertionInterceptor.getIfAvailable();
            if (interceptor == null) {
                throw new IllegalStateException("LevelUp Central Auth assertion signing is enabled but unavailable");
            }
            client.requestInterceptor(interceptor);
        }
        return client.build();
    }
}
