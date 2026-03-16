package com.zkx.fsrsvocab.modules.study.util;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudyTimeTest {

    @Test
    void businessDateShouldRespectConfiguredDayStartHour() {
        ZoneId shanghai = ZoneId.of("Asia/Shanghai");

        LocalDate beforeBoundary = StudyTime.businessDate(Instant.parse("2026-03-14T19:30:00Z"), shanghai, 4);
        LocalDate afterBoundary = StudyTime.businessDate(Instant.parse("2026-03-14T20:30:00Z"), shanghai, 4);

        assertEquals(LocalDate.of(2026, 3, 14), beforeBoundary);
        assertEquals(LocalDate.of(2026, 3, 15), afterBoundary);
    }

    @Test
    void toUserLocalFromUtcLdtShouldConvertFromUtcStorageSemantics() {
        LocalDateTime utcDueAt = LocalDateTime.of(2026, 3, 14, 12, 0);

        LocalDateTime userLocal = StudyTime.toUserLocalFromUtcLdt(utcDueAt, ZoneId.of("Asia/Shanghai"));

        assertEquals(LocalDateTime.of(2026, 3, 14, 20, 0), userLocal);
    }

    @Test
    void parseUserZoneOrDefaultShouldFallbackOnInvalidZone() {
        assertEquals(ZoneId.of("Asia/Shanghai"), StudyTime.parseUserZoneOrDefault("bad/zone"));
        assertEquals(ZoneId.of("Asia/Shanghai"), StudyTime.parseUserZoneOrDefault(" "));
    }
}
