package com.zkx.fsrsvocab.modules.study.fsrs;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/**
 * FSRS学习步骤解析器
 * <p>
 * 解析FSRS的学习步骤配置字符串,将其转换为Duration数组。
 * <p>
 * 支持的格式:
 * <ul>
 *   <li>时间单位: s(秒), m(分钟), h(小时), d(天)</li>
 *   <li>示例: "10m,30m,1h" 表示10分钟、30分钟、1小时</li>
 *   <li>多个步骤用逗号分隔</li>
 * </ul>
 * <p>
 * 提供两种解析模式:
 * <ul>
 *   <li>严格模式(parseStepsStrict): 格式错误时抛出异常</li>
 *   <li>宽松模式(parseSteps): 忽略无效的步骤,返回有效部分</li>
 * </ul>
 */
public final class FsrsStepParser {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("^(\\d+)([smhdSMHD])$");

    private FsrsStepParser() {
    }

    /**
     * 严格模式解析学习步骤
     * <p>
     * 要求所有步骤格式正确,任何格式错误都会抛出异常
     *
     * @param steps 步骤字符串,如"10m,30m,1h"
     * @return Duration数组
     * @throws IllegalArgumentException 当格式错误时
     */
    public static Duration[] parseStepsStrict(String steps) {
        if (steps == null) {
            return new Duration[0];
        }
        String s = steps.trim();
        if (s.isEmpty()) {
            return new Duration[0];
        }

        String[] parts = s.split(",");
        List<Duration> list = new ArrayList<>(parts.length);
        for (String raw : parts) {
            if (raw == null) {
                throw new IllegalArgumentException("steps contains null token");
            }
            String token = raw.trim();
            if (token.isEmpty()) {

                throw new IllegalArgumentException("steps contains empty token");
            }
            Duration d = parseOneStrict(token);
            if (d.isZero() || d.isNegative()) {
                throw new IllegalArgumentException("step duration must be positive: " + token);
            }
            list.add(d);
        }

        return list.toArray(new Duration[0]);
    }

    /**
     * 宽松模式解析学习步骤
     * <p>
     * 忽略格式错误的步骤,只返回有效的部分。
     * 适用于用户配置的容错处理。
     *
     * @param steps 步骤字符串,如"10m,30m,1h"
     * @return Duration数组,只包含有效的步骤
     */
    public static Duration[] parseSteps(String steps) {
        if (steps == null) {
            return new Duration[0];
        }
        String s = steps.trim();
        if (s.isEmpty()) {
            return new Duration[0];
        }

        String[] parts = s.split(",");
        List<Duration> list = new ArrayList<>();
        for (String raw : parts) {
            if (raw == null) {
                continue;
            }
            String p = raw.trim().toLowerCase(Locale.ROOT);
            if (p.isEmpty()) {
                continue;
            }

            Duration d = parseOneLenient(p);
            if (d != null && !d.isZero() && !d.isNegative()) {
                list.add(d);
            }
        }

        return list.toArray(new Duration[0]);
    }

    /**
     * 严格模式解析单个步骤
     *
     * @param token 单个步骤字符串,如"10m"
     * @return Duration对象
     * @throws IllegalArgumentException 当格式错误时
     */
    private static Duration parseOneStrict(String token) {
        String t = token.trim();
        Matcher m = TOKEN_PATTERN.matcher(t);
        if (!m.matches()) {
            throw new IllegalArgumentException("invalid step token: " + token);
        }

        long n;
        try {
            n = Long.parseLong(m.group(1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("invalid step number: " + token);
        }
        if (n <= 0) {
            throw new IllegalArgumentException("step number must be > 0: " + token);
        }

        char unit = Character.toLowerCase(m.group(2).charAt(0));
        return switch (unit) {
            case 's' -> Duration.ofSeconds(n);
            case 'm' -> Duration.ofMinutes(n);
            case 'h' -> Duration.ofHours(n);
            case 'd' -> Duration.ofDays(n);
            default -> throw new IllegalArgumentException("invalid step unit: " + token);
        };
    }

    /**
     * 宽松模式解析单个步骤
     * <p>
     * 格式错误时返回null而不是抛出异常
     *
     * @param token 单个步骤字符串,如"10m"
     * @return Duration对象,解析失败时返回null
     */
    private static Duration parseOneLenient(String token) {

        char unit = token.charAt(token.length() - 1);
        String numPart = token.substring(0, token.length() - 1).trim();
        if (numPart.isEmpty()) {
            return null;
        }

        long n;
        try {
            n = Long.parseLong(numPart);
        } catch (NumberFormatException e) {
            return null;
        }

        return switch (unit) {
            case 's' -> Duration.ofSeconds(n);
            case 'm' -> Duration.ofMinutes(n);
            case 'h' -> Duration.ofHours(n);
            case 'd' -> Duration.ofDays(n);
            default -> null;
        };
    }
}
