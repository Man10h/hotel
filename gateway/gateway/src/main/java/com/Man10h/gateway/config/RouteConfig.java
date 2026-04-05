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
                .path("/users/**")
                .uri("lb://user-service")
            )
            .route("auth-service", r -> r
                .path("/auth/**")
                .uri("lb://auth-service")
            )
            .route("room-service", r -> r
                .path("/rooms/**", "/rooms**")
                .uri("lb://room-service")
            )
            .route("booking-service", r -> r
                .path("/bookings/**", "/bookings")
                .uri("lb://booking-service")
            )
            .route("payment-service", r -> r
                .path("/payment/**")
                .uri("lb://payment-service")
            )
            .build();
    }
}
