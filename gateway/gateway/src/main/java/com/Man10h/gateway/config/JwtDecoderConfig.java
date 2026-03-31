package com.Man10h.gateway.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;


import javax.crypto.SecretKey;


@Configuration
@RequiredArgsConstructor
public class JwtDecoderConfig {

    private final SecretKey secretKey;

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        try {
            return NimbusReactiveJwtDecoder.withSecretKey(secretKey).build();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
