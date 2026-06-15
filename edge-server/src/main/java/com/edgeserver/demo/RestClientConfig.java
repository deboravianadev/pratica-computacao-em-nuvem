package com.edgeserver.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient cloudRestClient(
            RestClient.Builder builder,
            @Value("${cloud.api.base-url}") String cloudApiBaseUrl
    ) {
        return builder
                .baseUrl(cloudApiBaseUrl)
                .build();
    }
}