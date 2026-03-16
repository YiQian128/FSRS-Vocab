package com.zkx.fsrsvocab.modules.study.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * StudyTime：学习业务的时间口径工具（M4）。
 *
 * <p>统一约定（S1-1）：
 * <ul>
 *   <li>【存储/计算】全部使用 UTC：DB 中 DATETIME 的数值语义为 UTC 的 LocalDateTime。</li>
 *   <li>【FSRS】使用 Instant（UTC）进行调度与间隔计算。</li>
 *   <li>【统计/展示】按用户时区进行换日与展示（本轮先落地 daily stats 的换日口径）。</li>
 * </ul>
 */
public final class StudyTime {

    /** DB/内部计算统一使用的时区：UTC。 */
    public static final ZoneOffset UTC_OFFSET = ZoneOffset.UTC;

    /** 兼容默认用户时区（旧用户未设置 timezone_id 时使用）。 */
    public static final ZoneId DEFAULT_USER_ZONE = ZoneId.of("Asia/Shanghai");

    /** 默认换日边界：凌晨 4 点（业务日从 04:00 开始）。 */
    public static final int DEFAULT_DAY_START_HOUR = 4;

    private StudyTime() {
    }

    /** 当前时间点（Instant，UTC）。 */
    public static Instant nowInstantUtc() {
        return Instant.now();
    }

    /** 当前时间（LocalDateTime，UTC），用于 DB 写入/SQL 比较参数。 */
    public static LocalDateTime nowUtc() {
        return LocalDateTime.ofInstant(nowInstantUtc(), UTC_OFFSET);
    }

    /** Instant -> UTC LocalDateTime（用于 DB 存储/展示占位）。 */
    public static LocalDateTime utcLdtFromInstant(Instant instant) {
        if (instant == null) {
            return null;
        }
        return LocalDateTime.ofInstant(instant, UTC_OFFSET);
    }

    /** UTC LocalDateTime -> Instant（用于 FSRS reviewAt/due）。 */
    public static Instant instantFromUtcLdt(LocalDateTime utcLdt) {
        if (utcLdt == null) {
            return null;
        }
        return utcLdt.toInstant(UTC_OFFSET);
    }

    /**
     * 业务日（按用户时区 + dayStartHour 换日）。
     *
     * <p>公式：
     * <pre>
     * userLocal = LocalDateTime.ofInstant(nowInstant, userZone)
     * businessDate = userLocal.minusHours(dayStartHour).toLocalDate()
     * </pre>
     */
    public static LocalDate businessDate(Instant nowInstantUtc, ZoneId userZone, int dayStartHour) {
        ZoneId zone = (userZone != null ? userZone : DEFAULT_USER_ZONE);
        int h = normalizeDayStartHour(dayStartHour);
        LocalDateTime userLocal = userLocalFromInstant(nowInstantUtc, zone);
        return userLocal.minusHours(h).toLocalDate();
    }

    /** Instant(UTC) -> 用户本地 LocalDateTime（用于统计/未来展示）。 */
    public static LocalDateTime userLocalFromInstant(Instant nowInstantUtc, ZoneId userZone) {
        if (nowInstantUtc == null) {
            nowInstantUtc = nowInstantUtc();
        }
        ZoneId zone = (userZone != null ? userZone : DEFAULT_USER_ZONE);
        return LocalDateTime.ofInstant(nowInstantUtc, zone);
    }

    /**
     * UTC LocalDateTime（DB/内部语义） -> 用户本地 LocalDateTime（用于接口返回展示）。
     *
     * <p>注意：返回值不携带时区信息，但其“数值”已按 userZone 换算；前端直接展示即可。
     */
    public static LocalDateTime toUserLocalFromUtcLdt(LocalDateTime utcLdt, ZoneId userZone) {
        if (utcLdt == null) {
            return null;
        }
        ZoneId zone = (userZone != null ? userZone : DEFAULT_USER_ZONE);
        Instant instant = instantFromUtcLdt(utcLdt);
        return LocalDateTime.ofInstant(instant, zone);
    }
    /** 安全解析用户时区；非法/空值回退 DEFAULT_USER_ZONE。 */
    public static ZoneId parseUserZoneOrDefault(String timezoneId) {
        if (timezoneId == null || timezoneId.trim().isEmpty()) {
            return DEFAULT_USER_ZONE;
        }
        try {
            return ZoneId.of(timezoneId.trim());
        } catch (Exception ignore) {
            return DEFAULT_USER_ZONE;
        }
    }

    /** dayStartHour 规范化：允许 0~12，非法值回退默认 4。 */
    public static int normalizeDayStartHour(Integer dayStartHour) {
        if (dayStartHour == null) {
            return DEFAULT_DAY_START_HOUR;
        }
        int v = dayStartHour;
        if (v < 0 || v > 12) {
            return DEFAULT_DAY_START_HOUR;
        }
        return v;
    }

    // ----------------------------------------------------------------------
    // 时间工具统一收敛到 UTC 口径；旧兼容包装方法已移除。
    // ----------------------------------------------------------------------

}
