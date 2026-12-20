package com.engteach.system;

public record SystemStatus(
        String application,
        boolean nvidiaConfigured,
        boolean databaseConfigured,
        String nvidiaModel,
        boolean pilotEnabled) {}
