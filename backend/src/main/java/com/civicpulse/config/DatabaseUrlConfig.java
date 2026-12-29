package com.civicpulse.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

/**
 * Hosting providers (Neon, Render, Railway) give a URL like
 *   postgresql://user:password@host/dbname?sslmode=require
 * but JDBC needs jdbc:postgresql://host/dbname?... plus separate credentials.
 * If DATABASE_URL is set, convert it; otherwise the normal DB_URL / DB_USERNAME / DB_PASSWORD are used.
 */
public class DatabaseUrlConfig implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        String raw = env.getProperty("DATABASE_URL");
        if (raw == null || raw.isBlank()) return;
        raw = raw.trim();
        if (raw.startsWith("jdbc:")) {
            put(env, Map.of("spring.datasource.url", raw));
            return;
        }
        try {
            URI uri = new URI(raw.replaceFirst("^postgres://", "postgresql://"));
            Map<String, Object> props = new HashMap<>();
            int port = uri.getPort() == -1 ? 5432 : uri.getPort();
            String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
            props.put("spring.datasource.url", "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath() + query);
            if (uri.getUserInfo() != null) {
                String[] parts = uri.getUserInfo().split(":", 2);
                props.put("spring.datasource.username", java.net.URLDecoder.decode(parts[0], java.nio.charset.StandardCharsets.UTF_8));
                if (parts.length > 1) {
                    props.put("spring.datasource.password", java.net.URLDecoder.decode(parts[1], java.nio.charset.StandardCharsets.UTF_8));
                }
            }
            put(env, props);
        } catch (Exception e) {
            throw new IllegalStateException("DATABASE_URL is not a valid PostgreSQL URL", e);
        }
    }

    private static void put(ConfigurableEnvironment env, Map<String, ?> props) {
        env.getPropertySources().addFirst(new MapPropertySource("databaseUrl", new HashMap<>(props)));
    }
}
