package com.zkx.fsrsvocab.config.flyway;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.ErrorDetails;
import org.flywaydb.core.api.output.ValidateOutput;
import org.flywaydb.core.api.output.ValidateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevFlywayMigrationConfigTest {

    @Mock
    private Flyway flyway;

    @Test
    void migrationStrategyShouldRepairLegacyDevSeedMismatchOnly() {
        DevFlywayMigrationConfig config = new DevFlywayMigrationConfig();
        FlywayMigrationStrategy strategy = config.devFlywayMigrationStrategy();
        when(flyway.validateWithResult()).thenReturn(validateResult(List.of(legacySeedOutput(), pendingDevSeedOutput())));

        strategy.migrate(flyway);

        verify(flyway).repair();
        verify(flyway, never()).validate();
        verify(flyway).migrate();
    }

    @Test
    void migrationStrategyShouldAllowPendingSchemaMigration() {
        DevFlywayMigrationConfig config = new DevFlywayMigrationConfig();
        FlywayMigrationStrategy strategy = config.devFlywayMigrationStrategy();
        when(flyway.validateWithResult()).thenReturn(validateResult(List.of(pendingSchemaOutput())));

        strategy.migrate(flyway);

        verify(flyway, never()).repair();
        verify(flyway, never()).validate();
        verify(flyway).migrate();
    }

    @Test
    void migrationStrategyShouldRepairDevSeedDriftAndAllowPendingSchemaMigration() {
        DevFlywayMigrationConfig config = new DevFlywayMigrationConfig();
        FlywayMigrationStrategy strategy = config.devFlywayMigrationStrategy();
        when(flyway.validateWithResult()).thenReturn(validateResult(List.of(legacySeedOutput(), pendingSchemaOutput())));

        strategy.migrate(flyway);

        verify(flyway).repair();
        verify(flyway, never()).validate();
        verify(flyway).migrate();
    }

    @Test
    void migrationStrategyShouldFailFastForNonLegacyValidationIssues() {
        DevFlywayMigrationConfig config = new DevFlywayMigrationConfig();
        FlywayMigrationStrategy strategy = config.devFlywayMigrationStrategy();
        when(flyway.validateWithResult()).thenReturn(validateResult(List.of(schemaOutput())));

        strategy.migrate(flyway);

        verify(flyway, never()).repair();
        verify(flyway).validate();
        verify(flyway).migrate();
    }

    @Test
    void shouldRecognizeOnlyDevSeedIssues() {
        assertTrue(DevFlywayMigrationConfig.isOnlyDevSeedIssue(List.of(legacySeedOutput())));
        assertTrue(DevFlywayMigrationConfig.isOnlyDevSeedIssue(List.of(legacySeedOutputWithUnexpectedPath())));
        assertTrue(DevFlywayMigrationConfig.isOnlyDevSeedIssue(List.of(pendingDevSeedOutput())));
        assertFalse(DevFlywayMigrationConfig.isOnlyDevSeedIssue(List.of(schemaOutput())));
        assertFalse(DevFlywayMigrationConfig.isOnlyDevSeedIssue(List.of(legacySeedOutput(), schemaOutput())));
        assertTrue(DevFlywayMigrationConfig.isPendingMigration(pendingSchemaOutput()));
        assertFalse(DevFlywayMigrationConfig.isPendingMigration(schemaOutput()));
    }

    private ValidateResult validateResult(List<ValidateOutput> outputs) {
        return new ValidateResult(
                "11.7.2",
                "database",
                new ErrorDetails(null, "validation failed"),
                false,
                outputs.size(),
                outputs,
                List.of());
    }

    private ValidateOutput legacySeedOutput() {
        return new ValidateOutput(
                "999",
                "dev seed data",
                "classpath:db/dev_seed/V999__dev_seed_data.sql",
                new ErrorDetails(null, "checksum mismatch"));
    }

    private ValidateOutput legacySeedOutputWithUnexpectedPath() {
        return new ValidateOutput(
                "999",
                "legacy dev seed drift",
                "filesystem:history/V999__dev_seed_data.sql.sql",
                new ErrorDetails(null, "checksum mismatch"));
    }

    private ValidateOutput pendingDevSeedOutput() {
        return new ValidateOutput(
                "999",
                "dev seed data",
                "classpath:db/dev_seed/V999__dev_seed_data.sql",
                new ErrorDetails(null, "pending"));
    }

    private ValidateOutput schemaOutput() {
        return new ValidateOutput(
                "4",
                "study group per type active",
                "classpath:db/migration/V4__study_group_per_type_active.sql",
                new ErrorDetails(null, "checksum mismatch"));
    }

    private ValidateOutput pendingSchemaOutput() {
        return new ValidateOutput(
                "4",
                "study group per type active",
                "classpath:db/migration/V4__study_group_per_type_active.sql",
                new ErrorDetails(null, "pending"));
    }
}
