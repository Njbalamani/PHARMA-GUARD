package com.pharmaguard.api.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiterService;
    private final ObjectMapper objectMapper;

    @Value("${pharmaguard.rate-limit.login-limit:10}")
    private int loginLimit;

    @Value("${pharmaguard.rate-limit.login-window-seconds:60}")
    private int loginWindowSeconds;

    @Value("${pharmaguard.rate-limit.ai-limit:60}")
    private int aiLimit;

    @Value("${pharmaguard.rate-limit.ai-window-seconds:60}")
    private int aiWindowSeconds;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit;
        int window;
        String scope;
        if (path.equals("/api/auth/login") && request.getMethod().equals("POST")) {
            limit = loginLimit;
            window = loginWindowSeconds;
            scope = "login";
        } else if (path.startsWith("/api/ai/")) {
            limit = aiLimit;
            window = aiWindowSeconds;
            scope = "ai";
        } else {
            filterChain.doFilter(request, response);
            return;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = (forwarded != null && !forwarded.isBlank())
                ? forwarded.split(",")[0].trim()
                : request.getRemoteAddr();
        if (!rateLimiterService.allow(scope + ":" + ip, limit, window)) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "timestamp", Instant.now().toString(),
                    "status", 429,
                    "error", "Too Many Requests",
                    "message", "Rate limit exceeded. Retry after " + window + " seconds.",
                    "path", path
            ));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
