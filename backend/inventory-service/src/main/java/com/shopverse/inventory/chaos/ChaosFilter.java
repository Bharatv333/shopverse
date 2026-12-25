package com.shopverse.inventory.chaos;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Sleeps before every /api/** request when chaos.latency > 0. Simulates a slow database or a busy server.
// @EnableConfigurationProperties here, not @Component on ChaosProperties: @WebMvcTest loads every Filter
// but no plain @Component, so the properties must come WITH the filter, or the web tests fail to start.
@Component
@EnableConfigurationProperties(ChaosProperties.class)
public class ChaosFilter extends OncePerRequestFilter {

    private final ChaosProperties chaos;

    public ChaosFilter(ChaosProperties chaos) {
        this.chaos = chaos;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");    // never slow down /actuator
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long millis = chaos.getLatency().toMillis();
        if (millis > 0) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        chain.doFilter(request, response);
    }
}