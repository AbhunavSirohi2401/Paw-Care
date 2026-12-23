package com.pawcare.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "pawcare")
public record AppProperties(Jwt jwt, Cors cors, String seedMode, String supportEmail, String mailFrom, String frontendUrl,
                            String timezone, RateLimit rateLimit) {
    public boolean demoMode() {
        return "demo".equalsIgnoreCase(seedMode);
    }

    public boolean launchMode() {
        return "launch".equalsIgnoreCase(seedMode);
    }

    public record Jwt(String secret, long accessTokenMinutes, long refreshTokenDays) {}

    public record Cors(List<String> allowedOrigins) {}

    public record RateLimit(int authPerMinute, Integer assistantPerMinute) {
        public int assistantLimit() {
            return assistantPerMinute == null || assistantPerMinute <= 0 ? 20 : assistantPerMinute;
        }
    }
}
