package com.engteach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "engteach.database")
public record DatabaseProperties(String url, String username, String password) {

    public boolean isConfigured() {
        return !isBlank(url) && !isBlank(username) && !isBlank(password);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String toString() {
        return "DatabaseProperties[url=***, username=***, password=***]";
    }
}
