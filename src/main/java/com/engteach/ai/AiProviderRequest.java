package com.engteach.ai;

public record AiProviderRequest(String promptVersion, String systemInstructions, String userContent, int maxTokens) {}
