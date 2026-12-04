package org.BrainWaze.notification.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Component
public class ServiceAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger =
            LoggerFactory.getLogger(ServiceAuthenticationFilter.class);

    public static final String SERVICE_TOKEN_HEADER = "X-Service-Token";
    public static final String SERVICE_AUTHORITY = "ROLE_NOTIFICATION_SERVICE";

    private final String serviceToken;

    public ServiceAuthenticationFilter(
            @Value("${security.service.token:}") String serviceToken
    ) {
        this.serviceToken = serviceToken;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String providedToken = request.getHeader(SERVICE_TOKEN_HEADER);

        boolean configured = StringUtils.hasText(serviceToken);
        boolean provided = StringUtils.hasText(providedToken);

        boolean matches = configured
                && provided
                && MessageDigest.isEqual(
                serviceToken.getBytes(StandardCharsets.UTF_8),
                providedToken.getBytes(StandardCharsets.UTF_8)
        );

        // Diagnostic only: never log either token value.
        if (request.getRequestURI().startsWith("/api/notifications/internal")) {
            logger.warn(
                    "Service auth check: configured={}, provided={}, matches={}",
                    configured,
                    provided,
                    matches
            );
        }

        if (matches) {
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            "notification-service-caller",
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(SERVICE_AUTHORITY)
                            )
                    );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}