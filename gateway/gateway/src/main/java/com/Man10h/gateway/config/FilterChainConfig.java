package com.Man10h.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;


import java.util.Arrays;

@Configuration
@EnableWebFluxSecurity
public class FilterChainConfig {

    @Value("${frontend}")
    private String frontend;


    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOriginPatterns(Arrays.asList("*")); // ✅ FIX
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

//    @Bean
//    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
//
//        JwtGrantedAuthoritiesConverter gac = new JwtGrantedAuthoritiesConverter();
//        gac.setAuthorityPrefix("");
//        gac.setAuthoritiesClaimName("roles");
//
//        JwtAuthenticationConverter delegate = new JwtAuthenticationConverter();
//        delegate.setJwtGrantedAuthoritiesConverter(gac);
//
//        ReactiveJwtAuthenticationConverterAdapter reactiveConverter =
//            new ReactiveJwtAuthenticationConverterAdapter(delegate);
//
//        return http
//            .csrf(ServerHttpSecurity.CsrfSpec::disable)
//            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
//
//            .authorizeExchange(exchange -> exchange
//                .pathMatchers("/users/register", "/users/login", "/users/resend**", "/users/verify**").permitAll()
//                .pathMatchers("/users/profile").hasAnyAuthority("ROLE_USER")
//                .anyExchange().authenticated()
//            )
//
//            .oauth2ResourceServer(oauth2 ->
//                oauth2.jwt(jwt -> {
//                    jwt.jwtAuthenticationConverter(jwt2 ->
//                        reactiveConverter.convert(jwt2)
//                            .doOnNext(auth -> System.out.println(
//                                ">>> Authorities: " + auth.getAuthorities()  // xem log này
//                            ))
//                    );
//                })
//            )
//
//            .build();
//    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeExchange(ex -> ex.anyExchange().permitAll())
            .build();
    }
}
