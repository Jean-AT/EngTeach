package com.engteach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "engteach.identity")
public record IdentityProperties(String secret) {}
