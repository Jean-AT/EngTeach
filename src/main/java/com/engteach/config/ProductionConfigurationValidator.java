package com.engteach.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public final class ProductionConfigurationValidator implements InitializingBean {

    private final NvidiaProperties nvidiaProperties;
    private final DatabaseProperties databaseProperties;
    private final IdentityProperties identityProperties;

    public ProductionConfigurationValidator(
            NvidiaProperties nvidiaProperties,
            DatabaseProperties databaseProperties,
            IdentityProperties identityProperties) {
        this.nvidiaProperties = nvidiaProperties;
        this.databaseProperties = databaseProperties;
        this.identityProperties = identityProperties;
    }

    @Override
    public void afterPropertiesSet() {
        List<String> missingVariables = new ArrayList<>();
        if (!nvidiaProperties.isConfigured()) {
            missingVariables.add("NVIDIA_API_KEY");
        }
        if (isBlank(databaseProperties.url())) {
            missingVariables.add("DATABASE_URL");
        }
        if (isBlank(databaseProperties.username())) {
            missingVariables.add("DATABASE_USERNAME");
        }
        if (isBlank(databaseProperties.password())) {
            missingVariables.add("DATABASE_PASSWORD");
        }
        if (isBlank(identityProperties.secret()) || identityProperties.secret().startsWith("replace-with-")) {
            missingVariables.add("ENGTEACH_IDENTITY_SECRET");
        }

        if (!missingVariables.isEmpty()) {
            throw new MissingProductionConfigurationException(missingVariables);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
