package com.example.codematch.demo;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 20 sign-in or sign-up attempts per address per minute. The microservices setup uses Redis in the gateway. */
@Component
class SignInLimiter extends OncePerRequestFilter {

    private static final int PER_MINUTE = 20;
    private final Map<String, Integer> attempts = new ConcurrentHashMap<>();
    private long minute;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getRequestURI().startsWith("/api/auth/") && count(request.getRemoteAddr()) > PER_MINUTE) {
            response.sendError(429, "Too many attempts. Try again in a minute.");
            return;
        }
        chain.doFilter(request, response);
    }

    private synchronized int count(String address) {
        long now = System.currentTimeMillis() / 60_000;
        if (now != minute) {
            minute = now;
            attempts.clear();
        }
        return attempts.merge(address, 1, Integer::sum);
    }
}
