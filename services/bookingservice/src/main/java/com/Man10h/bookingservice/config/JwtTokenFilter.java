package com.Man10h.bookingservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtTokenFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try{
            String userId = request.getHeader("X-Auth-User-Id");
            String roles  = request.getHeader("X-Auth-Roles");
            String scopes = request.getHeader("X-Auth-Scopes");

            if (userId != null && (hasText(roles) || hasText(scopes))) {
                log.info("User ID: " + userId);
                List<GrantedAuthority> authorities = new ArrayList<>();
                authorities.addAll(parseAuthorities(roles, false));
                authorities.addAll(parseAuthorities(scopes, true));

                UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userId, null, authorities);

                SecurityContextHolder.getContext().setAuthentication(auth);
            }

            filterChain.doFilter(request, response);
        } catch (Exception e) {
            log.error(e.getMessage());
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
        }
    }

    private List<GrantedAuthority> parseAuthorities(String rawHeaderValue, boolean isScope) {
        if (!hasText(rawHeaderValue)) {
            return List.of();
        }

        return Arrays.stream(rawHeaderValue.split(","))
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .map(value -> isScope ? "SCOPE_" + value : value)
            .map(SimpleGrantedAuthority::new)
            .collect(Collectors.toList());
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}
