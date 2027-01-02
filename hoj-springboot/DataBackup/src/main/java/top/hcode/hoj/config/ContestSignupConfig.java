package top.hcode.hoj.config;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * 校赛报名可配置开关与时间窗口配置
 */
@Data
@Slf4j(topic = "hoj")
@RefreshScope
@Configuration
@ConfigurationProperties(prefix = "contest-signup")
public class ContestSignupConfig {

    public static final String STATE_OPEN = "OPEN";
    public static final String STATE_DISABLED = "DISABLED";
    public static final String STATE_NOT_STARTED = "NOT_STARTED";
    public static final String STATE_ENDED = "ENDED";

    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter[] LOCAL_DATE_TIME_FORMATTERS = new DateTimeFormatter[]{
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    };

    /**
     * 当前赛事活动唯一标识（用于数据库隔离不同届次校赛）
     */
    private String contestKey = "usts-2027";

    /**
     * 页面展示标题
     */
    private String title = "苏州科技大学程序设计校赛报名";

    /**
     * 是否开启报名通道
     */
    private Boolean enabled = true;

    /**
     * 顶部导航栏“校赛报名”入口是否可见（未显式配置时跟随 enabled）
     */
    private Boolean navVisible;

    /**
     * 报名开始时间（格式：yyyy-MM-dd HH:mm:ss，留空不限开始时间）
     */
    private String startTime = "";

    /**
     * 报名截止时间（格式：yyyy-MM-dd HH:mm:ss，留空不限截止时间）
     */
    private String endTime = "";

    /**
     * 解析起止时间所使用的时区（默认 Asia/Shanghai）
     */
    private String timeZone = "Asia/Shanghai";

    public boolean isNavVisible() {
        if (navVisible != null) {
            return navVisible;
        }
        return Boolean.TRUE.equals(enabled) && StrUtil.isNotBlank(contestKey);
    }

    public ZoneId resolveZoneId() {
        if (StrUtil.isBlank(timeZone)) {
            return ZoneId.of("Asia/Shanghai");
        }
        try {
            return ZoneId.of(timeZone.trim());
        } catch (Exception e) {
            log.warn("[ContestSignup] Invalid timeZone '{}', fallback to Asia/Shanghai", timeZone);
            return ZoneId.of("Asia/Shanghai");
        }
    }

    public WindowEvaluation evaluate() {
        return evaluate(new Date());
    }

    public WindowEvaluation evaluate(Date now) {
        Date effectiveNow = now != null ? now : new Date();
        ZoneId zoneId = resolveZoneId();

        Date parsedStart = null;
        Date parsedEnd = null;
        String displayStart = null;
        String displayEnd = null;

        if (StrUtil.isNotBlank(startTime)) {
            try {
                parsedStart = parseTime(startTime, zoneId, false);
                displayStart = formatTime(parsedStart, zoneId);
            } catch (IllegalArgumentException e) {
                log.error("[ContestSignup] Invalid start-time '{}': {}", startTime, e.getMessage());
                return new WindowEvaluation(false, STATE_DISABLED, "校赛报名时间配置异常，请联系管理员", null, null);
            }
        }

        if (StrUtil.isNotBlank(endTime)) {
            try {
                parsedEnd = parseTime(endTime, zoneId, true);
                displayEnd = formatTime(parsedEnd, zoneId);
            } catch (IllegalArgumentException e) {
                log.error("[ContestSignup] Invalid end-time '{}': {}", endTime, e.getMessage());
                return new WindowEvaluation(false, STATE_DISABLED, "校赛报名时间配置异常，请联系管理员", displayStart, null);
            }
        }

        if (parsedStart != null && parsedEnd != null && parsedStart.after(parsedEnd)) {
            log.error("[ContestSignup] start-time '{}' is after end-time '{}'", displayStart, displayEnd);
            return new WindowEvaluation(false, STATE_DISABLED, "校赛报名起止时间配置无效，请联系管理员", displayStart, displayEnd);
        }

        if (!Boolean.TRUE.equals(enabled) || StrUtil.isBlank(contestKey)) {
            return new WindowEvaluation(false, STATE_DISABLED, "当前校赛报名通道暂未开放", displayStart, displayEnd);
        }

        if (parsedStart != null && effectiveNow.before(parsedStart)) {
            return new WindowEvaluation(false, STATE_NOT_STARTED,
                    "报名尚未开始（开放时间：" + displayStart + "）", displayStart, displayEnd);
        }

        if (parsedEnd != null && effectiveNow.after(parsedEnd)) {
            return new WindowEvaluation(false, STATE_ENDED,
                    "本次校赛报名已截止（截止时间：" + displayEnd + "）", displayStart, displayEnd);
        }

        return new WindowEvaluation(true, STATE_OPEN, "", displayStart, displayEnd);
    }

    public static Date parseTime(String raw, ZoneId zoneId, boolean endOfDayIfDateOnly) {
        String trimmed = raw.trim();
        for (DateTimeFormatter formatter : LOCAL_DATE_TIME_FORMATTERS) {
            try {
                LocalDateTime ldt = LocalDateTime.parse(trimmed, formatter);
                return Date.from(ldt.atZone(zoneId).toInstant());
            } catch (DateTimeParseException ignored) {
            }
        }
        try {
            LocalDate ld = LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE);
            LocalDateTime ldt = endOfDayIfDateOnly ? ld.atTime(23, 59, 59) : ld.atStartOfDay();
            return Date.from(ldt.atZone(zoneId).toInstant());
        } catch (DateTimeParseException ignored) {
        }
        try {
            OffsetDateTime odt = OffsetDateTime.parse(trimmed);
            return Date.from(odt.toInstant());
        } catch (DateTimeParseException ignored) {
        }
        throw new IllegalArgumentException("Unsupported date-time format: " + raw);
    }

    public static String formatTime(Date date, ZoneId zoneId) {
        if (date == null) {
            return null;
        }
        ZonedDateTime zdt = Instant.ofEpochMilli(date.getTime()).atZone(zoneId);
        return DISPLAY_FORMATTER.format(zdt);
    }

    @Getter
    public static class WindowEvaluation {
        private final boolean open;
        private final String state;
        private final String message;
        private final String startTime;
        private final String endTime;

        public WindowEvaluation(boolean open, String state, String message, String startTime, String endTime) {
            this.open = open;
            this.state = state;
            this.message = message;
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }
}
