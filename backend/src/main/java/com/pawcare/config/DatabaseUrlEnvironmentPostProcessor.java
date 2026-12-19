package com.pawcare.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Lets you paste a provider connection string (Neon, Supabase, Render, Railway) as DATABASE_URL, e.g.
 * postgresql://user:pass@host/db?sslmode=require. It is converted to a JDBC URL plus username/password.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        String raw = env.getProperty("DATABASE_URL");
        if (raw == null || raw.isBlank() || raw.startsWith("jdbc:")) return;
        if (!(raw.startsWith("postgres://") || raw.startsWith("postgresql://"))) return;
        URI uri = URI.create(raw.replaceFirst("^postgres(ql)?://", "http://"));
        Map<String, Object> props = new HashMap<>();
        String query = uri.getRawQuery();
        if (query == null || !query.contains("sslmode")) {
            query = (query == null ? "" : query + "&") + "sslmode=require";
        }
        // channel_binding is a libpq option the JDBC driver does not need
        query = query.replaceAll("(^|&)channel_binding=[^&]*", "").replaceFirst("^&", "");
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        props.put("spring.datasource.url", "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath() + "?" + query);
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null) {
            String[] parts = userInfo.split(":", 2);
            props.put("spring.datasource.username", java.net.URLDecoder.decode(parts[0], java.nio.charset.StandardCharsets.UTF_8));
            if (parts.length > 1) {
                props.put("spring.datasource.password", java.net.URLDecoder.decode(parts[1], java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        env.getPropertySources().addFirst(new MapPropertySource("pawcareDatabaseUrl", props));
    }
}
