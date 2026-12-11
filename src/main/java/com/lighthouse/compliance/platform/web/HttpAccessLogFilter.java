package com.lighthouse.compliance.platform.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.event.Level;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class HttpAccessLogFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long started = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            int status = response.getStatus();
            boolean probe = request.getRequestURI().startsWith("/actuator/");
            Level level = probe ? Level.DEBUG : status >= 500 ? Level.ERROR : status >= 400 ? Level.WARN : Level.INFO;
            log.atLevel(level)
                    .addKeyValue("operation", "http.request")
                    .addKeyValue("method", request.getMethod())
                    .addKeyValue("route", RouteNames.of(request))
                    .addKeyValue("status", status)
                    .addKeyValue("durationMs", (System.nanoTime() - started) / 1_000_000)
                    .addKeyValue("outcome", outcome(status))
                    .log("http.request");
        }
    }

    private static String outcome(int status) {
        if (status == 401 || status == 403) {
            return "denied";
        }
        if (status == 429) {
            return "rate_limited";
        }
        if (status >= 500) {
            return "failed";
        }
        return status >= 400 ? "rejected" : "success";
    }
}
