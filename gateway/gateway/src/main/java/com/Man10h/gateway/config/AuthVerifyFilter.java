package com.Man10h.gateway.config;

import com.Man10h.gateway.model.ClaimsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@Order(-1)
@Slf4j
public class AuthVerifyFilter implements GlobalFilter {

    private final WebClient authClient;

    public AuthVerifyFilter(WebClient.Builder builder,
                            @Value("${authservice.url}") String authUrl) {
        this.authClient = builder.baseUrl(authUrl).build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (isPublicPath(exchange)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders()
            .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.info("Auth header not present");
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        return authClient.post()
            .uri("/auth/verify")
            .header(HttpHeaders.AUTHORIZATION, authHeader)
            .retrieve()
            .bodyToMono(ClaimsResponse.class)
            .flatMap(claims -> {
                log.info("Info user: {} {}", claims.userId(), claims.email());

                ServerHttpRequest.Builder requestBuilder = exchange.getRequest().mutate()
                    .header("X-Auth-User-Id", claims.userId())
                    .headers(h -> {
                        h.remove(HttpHeaders.AUTHORIZATION);
                        h.remove("X-Auth-Roles");
                        h.remove("X-Auth-Scopes");
                    });

                String rolesHeader = toHeaderValue(claims.roles());
                if (!rolesHeader.isBlank()) {
                    requestBuilder.header("X-Auth-Roles", rolesHeader);
                }

                String scopesHeader = toHeaderValue(claims.scopes());
                if (!scopesHeader.isBlank()) {
                    requestBuilder.header("X-Auth-Scopes", scopesHeader);
                }

                return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
            })
            .onErrorResume(WebClientResponseException.Unauthorized.class, e -> {
                log.error("{} {} Failed to /auth/verify", e.getMessage(), e.getResponseBodyAsString());
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            });
    }

    private boolean isPublicPath(ServerWebExchange request) {
        String path = request.getRequest().getURI().getPath();
        HttpMethod method = request.getRequest().getMethod();
        log.info(path);

        if (method == HttpMethod.GET && path.startsWith("/rooms")) {
            return true;
        }

        if (path.equals("/") && method == HttpMethod.GET) {
            return true;
        }

        return
            (path.startsWith("/auth/login") && method == HttpMethod.POST) ||
                (path.startsWith("/auth/register") && method == HttpMethod.POST) ||
                (path.startsWith("/users/register") && method == HttpMethod.POST) ||
                (path.startsWith("/users/check") && method == HttpMethod.POST) ||
                (path.startsWith("/auth/verify") && method == HttpMethod.POST) ||
                (path.startsWith("/rooms/search") && method == HttpMethod.POST) ||
                (path.startsWith("/payment/callback") && (method == HttpMethod.POST || method == HttpMethod.GET)) ||
                (path.startsWith("/payment/vnpay-ipn") && (method == HttpMethod.POST || method == HttpMethod.GET)) ||
                (path.startsWith("/payment/txn/") && method == HttpMethod.GET);
    }

    private String toHeaderValue(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        return String.join(",", values);
    }
}
