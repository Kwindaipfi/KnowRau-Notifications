package org.BrainWaze.notification.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    private static final String ACCESS_TOKEN_COOKIE = "accessToken";

    private static final org.slf4j.Logger logger =
            org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        boolean alreadyAuthenticated =
                SecurityContextHolder.getContext().getAuthentication() != null;

        if (!alreadyAuthenticated) {

            String token = extractBearerToken(request);

            // If no Bearer token exists, try the accessToken cookie.
            if (!StringUtils.hasText(token)) {
                token = extractCookieToken(request);
            }

            if (StringUtils.hasText(token)) {

                try {
                    Claims claims = jwtService.parse(token);

                    String userId = jwtService.extractUserId(claims);
                    String role = jwtService.extractRole(claims);

                    if (StringUtils.hasText(userId)) {

                        List<SimpleGrantedAuthority> authorities =
                                new ArrayList<>();

                        authorities.add(
                                new SimpleGrantedAuthority("ROLE_USER")
                        );

                        if (StringUtils.hasText(role)) {
                            authorities.add(
                                    new SimpleGrantedAuthority("ROLE_" + role)
                            );
                        }

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userId,
                                        null,
                                        authorities
                                );

                        authentication.setDetails(
                                new WebAuthenticationDetailsSource()
                                        .buildDetails(request)
                        );

                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);
                    }

                } catch (Exception ex) {

                    SecurityContextHolder.clearContext();

                    logger.warn(
                            "JWT authentication failed: {}",
                            ex.getMessage()
                    );
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractBearerToken(HttpServletRequest request) {

        String header = request.getHeader("Authorization");

        if (StringUtils.hasText(header)
                && header.startsWith("Bearer ")) {

            return header.substring(7);
        }

        return null;
    }

    private String extractCookieToken(HttpServletRequest request) {

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {

            if (ACCESS_TOKEN_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }
}