package com.Man10h.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {
    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()

            .route("user-service", r -> r
                .path("/users/profile")
                .uri("lb://user-service")
            )
            .route("user-service-register", r -> r
                .path("/users/register", "/users/login", "/users/check")
                .and()
                .remoteAddr("127.0.0.1", "10.0.0.0/8")
                .uri("lb://user-service")
            )
            .route("auth-service", r -> r
                .path("/auth/login", "/auth/register")
                .uri("lb://auth-service")
            )
            .route("auth-service-verify", r -> r
                .path("/auth/verify")
                .and()
                .remoteAddr("127.0.0.1", "10.0.0.0/8")
                .uri("lb://auth-service")
            )
            .build();
    }
}
