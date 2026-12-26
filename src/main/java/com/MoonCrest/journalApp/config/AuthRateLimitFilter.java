package com.MoonCrest.journalApp.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.MoonCrest.journalApp.dto.ApiErrorResponse;
import com.MoonCrest.journalApp.service.AuthRateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AuthRateLimitFilter.class);

    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/auth/login",
            "/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/register"
    );

    private final AuthRateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    public AuthRateLimitFilter(
            AuthRateLimitService rateLimitService,
            ObjectMapper objectMapper) {
        this.rateLimitService = rateLimitService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod())
                || !RATE_LIMITED_PATHS.contains(pathWithinApplication(request));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {
        try {
            if (!rateLimitService.tryAcquire(
                    "authentication",
                    request.getRemoteAddr())) {
                response.setHeader(
                        "Retry-After",
                        Long.toString(rateLimitService.retryAfterSeconds())
                );
                writeError(
                        response,
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many authentication attempts",
                        request.getRequestURI()
                );
                return;
            }
        } catch (DataAccessException exception) {
            LOGGER.error(
                    "Authentication rate limiting is unavailable",
                    exception
            );
            writeError(
                    response,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Authentication is temporarily unavailable",
                    request.getRequestURI()
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeError(
            HttpServletResponse response,
            HttpStatus status,
            String message,
            String path) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiErrorResponse.of(status, message, path)
        );
    }

    private String pathWithinApplication(HttpServletRequest request) {
        return request.getRequestURI().substring(
                request.getContextPath().length()
        );
    }
}
