package com.zkx.fsrsvocab.config.flyway;

import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.api.output.ValidateOutput;
import org.flywaydb.core.api.output.ValidateResult;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/**
 * Dev-only Flyway hardening for legacy mutable seed data.
 * <p>
 * Historical development databases may already have applied V999 with an older checksum.
 * We auto-repair only that legacy seed migration so dev startup stays stable,
 * while any real schema migration mismatch still fails fast.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DevFlywayMigrationConfig {

    static final String DEV_SEED_LOCATION = "db/dev_seed/";

    @Bean
    FlywayMigrationStrategy devFlywayMigrationStrategy() {
        return flyway -> {
            ValidateResult result = flyway.validateWithResult();
            if (!result.validationSuccessful) {
                List<ValidateOutput> invalidMigrations = result.invalidMigrations;
                List<ValidateOutput> repairableDevSeedIssues = invalidMigrations.stream()
                        .filter(output -> isDevSeedMigration(output) && !isPendingMigration(output))
                        .toList();
                List<ValidateOutput> blockingIssues = invalidMigrations.stream()
                        .filter(output -> !isDevSeedMigration(output))
                        .filter(output -> !isPendingMigration(output))
                        .toList();

                if (!repairableDevSeedIssues.isEmpty()) {
                    log.warn("Flyway dev-seed drift detected. Running repair before migrate.");
                    flyway.repair();
                }

                if (!blockingIssues.isEmpty()) {
                    log.error("Flyway validation failed with non-dev-seed issues: {}", summarizeInvalidMigrations(blockingIssues));
                    flyway.validate();
                }
            }
            flyway.migrate();
        };
    }

    static boolean isOnlyDevSeedIssue(List<ValidateOutput> invalidMigrations) {
        if (invalidMigrations == null || invalidMigrations.isEmpty()) {
            return false;
        }
        return invalidMigrations.stream().allMatch(DevFlywayMigrationConfig::isDevSeedMigration);
    }

    private static boolean isDevSeedMigration(ValidateOutput output) {
        if (output == null) {
            return false;
        }
        String filepath = output.filepath;
        String description = output.description;
        return matchesDevSeedPath(filepath) || matchesDevSeedDescription(description);
    }

    static boolean isPendingMigration(ValidateOutput output) {
        if (output == null || output.errorDetails == null || output.errorDetails.errorMessage == null) {
            return false;
        }
        String message = output.errorDetails.errorMessage.toLowerCase();
        return message.contains("pending") || message.contains("not applied");
    }

    private static boolean matchesDevSeedPath(String filepath) {
        if (filepath == null || filepath.isBlank()) {
            return false;
        }
        String normalizedPath = filepath.replace('\\', '/');
        return normalizedPath.contains(DEV_SEED_LOCATION);
    }

    private static boolean matchesDevSeedDescription(String description) {
        return description != null && description.toLowerCase().contains("dev seed");
    }

    private static String summarizeInvalidMigrations(List<ValidateOutput> invalidMigrations) {
        if (invalidMigrations == null || invalidMigrations.isEmpty()) {
            return "[]";
        }
        return invalidMigrations.stream()
                .map(output -> {
                    if (output == null) {
                        return "<null>";
                    }
                    return "version=" + output.version
                            + ", description=" + output.description
                            + ", filepath=" + output.filepath;
                })
                .toList()
                .toString();
    }
}
