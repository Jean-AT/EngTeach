package com.engteach.config;

import java.util.List;

public final class MissingProductionConfigurationException extends IllegalStateException {

    private final List<String> missingEnvironmentVariables;

    public MissingProductionConfigurationException(List<String> missingEnvironmentVariables) {
        super("Missing required production configuration. Set these server environment variables: "
                + String.join(", ", missingEnvironmentVariables));
        this.missingEnvironmentVariables = List.copyOf(missingEnvironmentVariables);
    }

    public List<String> getMissingEnvironmentVariables() {
        return missingEnvironmentVariables;
    }
}
