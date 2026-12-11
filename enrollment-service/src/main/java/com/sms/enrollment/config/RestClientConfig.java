package com.sms.enrollment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/** HTTP clients used to verify that a student and course exist before enrolling. */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient studentServiceClient(RestClient.Builder builder,
                                           @Value("${app.services.student-service-url}") String baseUrl) {
        return build(builder, baseUrl);
    }

    @Bean
    public RestClient courseServiceClient(RestClient.Builder builder,
                                          @Value("${app.services.course-service-url}") String baseUrl) {
        return build(builder, baseUrl);
    }

    /** Timeouts keep a hung service from tying up our request threads. */
    private static RestClient build(RestClient.Builder builder, String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        return builder.clone().baseUrl(baseUrl).requestFactory(factory).build();
    }
}
