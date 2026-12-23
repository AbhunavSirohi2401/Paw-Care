package com.pawcare.security;

import com.pawcare.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Simple fixed-window, per-IP rate limit for authentication endpoints (brute-force protection) and the site assistant. */
public class RateLimitFilter extends OncePerRequestFilter {
    private record Window(long minute, AtomicInteger count) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int limit;
    private final int assistantLimit;

    public RateLimitFilter(AppProperties props) {
        this.limit = props.rateLimit().authPerMinute();
        this.assistantLimit = props.rateLimit().assistantLimit();
    }

    private static boolean isAssistant(String path) {
        return path.endsWith("/assistant/chat");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String p = request.getRequestURI();
        return !"POST".equals(request.getMethod())
                || !(p.endsWith("/auth/login") || p.endsWith("/auth/register") || p.endsWith("/auth/forgot-password")
                || p.endsWith("/auth/reset-password") || isAssistant(p));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long minute = System.currentTimeMillis() / 60_000;
        String key = req.getRemoteAddr() + "|" + req.getRequestURI();
        Window w = windows.compute(key, (k, old) -> old == null || old.minute != minute
                ? new Window(minute, new AtomicInteger()) : old);
        boolean assistant = isAssistant(req.getRequestURI());
        if (w.count.incrementAndGet() > (assistant ? assistantLimit : limit)) {
            res.setStatus(429);
            res.setContentType("application/json");
            res.getWriter().write(assistant
                    ? "{\"status\":429,\"message\":\"You're asking very quickly. Please wait a minute and try again.\"}"
                    : "{\"status\":429,\"message\":\"Too many attempts. Please wait a minute and try again.\"}");
            return;
        }
        if (windows.size() > 10_000) windows.entrySet().removeIf(e -> e.getValue().minute != minute);
        chain.doFilter(req, res);
    }
}
