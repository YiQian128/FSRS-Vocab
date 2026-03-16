package com.zkx.fsrsvocab.modules.study.fsrs;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FsrsStepParserTest {

    @Test
    void parseStepsStrictShouldSupportMixedUnitsAndWhitespace() {
        Duration[] steps = FsrsStepParser.parseStepsStrict("10m, 2H, 1d");

        assertArrayEquals(new Duration[] {
                Duration.ofMinutes(10),
                Duration.ofHours(2),
                Duration.ofDays(1)
        }, steps);
    }

    @Test
    void parseStepsStrictShouldRejectZeroOrMalformedTokens() {
        IllegalArgumentException zero = assertThrows(IllegalArgumentException.class,
                () -> FsrsStepParser.parseStepsStrict("0m"));
        IllegalArgumentException malformed = assertThrows(IllegalArgumentException.class,
                () -> FsrsStepParser.parseStepsStrict("10m, later"));

        assertEquals("step number must be > 0: 0m", zero.getMessage());
        assertEquals("invalid step token: later", malformed.getMessage());
    }

    @Test
    void parseStepsShouldIgnoreInvalidTokens() {
        Duration[] steps = FsrsStepParser.parseSteps("10m, later, 0m, 30m");

        assertArrayEquals(new Duration[] {
                Duration.ofMinutes(10),
                Duration.ofMinutes(30)
        }, steps);
    }
}
