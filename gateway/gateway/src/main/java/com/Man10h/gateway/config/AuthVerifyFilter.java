package com.Man10h.gateway.config;

import com.Man10h.gateway.model.ClaimsResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Order(-1)
public class AuthVerifyFilter implements GlobalFilter {

    private final WebClient authClient;

    public AuthVerifyFilter(WebClient.Builder builder,
                            @Value("${authservice.url}") String authUrl) {
        this.authClient = builder.baseUrl(authUrl).build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().toString();

        // Bỏ qua các path public
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders()
            .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        // Gọi Auth Service để verify
        return authClient.post()
            .uri("/auth/verify")
            .header(HttpHeaders.AUTHORIZATION, authHeader)
            .retrieve()
            .bodyToMono(ClaimsResponse.class)
            .flatMap(claims -> {
                // Inject claims vào header cho downstream
                ServerHttpRequest mutated = exchange.getRequest().mutate()
                    .header("X-Auth-User-Id", claims.userId())
                    .header("X-Auth-Roles", String.join(",", claims.roles()))
                    .headers(h -> h.remove(HttpHeaders.AUTHORIZATION))
                    .build();
                return chain.filter(exchange.mutate().request(mutated).build());
            })
            .onErrorResume(WebClientResponseException.Unauthorized.class, e -> {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            });
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/auth/login")
            || path.startsWith("/auth/refresh")
            || path.startsWith("/users/register");
    }
}
