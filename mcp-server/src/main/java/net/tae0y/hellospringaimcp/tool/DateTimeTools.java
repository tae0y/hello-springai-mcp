package net.tae0y.hellospringaimcp.tool;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class DateTimeTools {

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String DEFAULT_TZ = "Asia/Seoul";

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

    /**
     * Parse "YYYY-MM-DD HH:MM:SS" or "YYYY-MM-DD" into a ZonedDateTime.
     * Throws IllegalArgumentException with a clear message on failure.
     */
    private ZonedDateTime parseStandardTimestamp(String ts, String timezone) {
        ZoneId zone = ZoneId.of(timezone); // throws ZoneRulesException for unknown IDs
        String s = ts.trim();
        try {
            LocalDateTime ldt = LocalDateTime.parse(s, DATETIME_FMT);
            return ldt.atZone(zone);
        } catch (DateTimeParseException ignored) {
        }
        try {
            LocalDate ld = LocalDate.parse(s, DATE_FMT);
            return ld.atStartOfDay(zone);
        } catch (DateTimeParseException ignored) {
        }
        throw new IllegalArgumentException(
            "Invalid timestamp format: '" + ts + "'. " +
            "Expected format: 'YYYY-MM-DD HH:MM:SS' or 'YYYY-MM-DD'. " +
            "Examples: '2024-01-15 14:30:00' or '2024-01-15'"
        );
    }

    private boolean isDateOnly(String ts) {
        return !ts.contains(":");
    }

    /**
     * Format absolute seconds into a human-readable string like "3 hours, 10 minutes".
     */
    private String formatTimedelta(long absSeconds) {
        long days = absSeconds / 86400;
        long hours = (absSeconds % 86400) / 3600;
        long minutes = (absSeconds % 3600) / 60;
        long secs = absSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append(days == 1 ? " day" : " days");
        if (hours > 0) { if (sb.length() > 0) sb.append(", "); sb.append(hours).append(hours == 1 ? " hour" : " hours"); }
        if (minutes > 0) { if (sb.length() > 0) sb.append(", "); sb.append(minutes).append(minutes == 1 ? " minute" : " minutes"); }
        if (secs > 0 || sb.length() == 0) { if (sb.length() > 0) sb.append(", "); sb.append(secs).append(secs == 1 ? " second" : " seconds"); }
        return sb.toString();
    }

    /**
     * Korean public holidays (fixed + lunisolar approximations).
     * Uses a simple rule-based approach for the most common holidays.
     */
    private String getKoreanHolidayName(LocalDate date) {
        int month = date.getMonthValue();
        int day = date.getDayOfMonth();

        // Fixed solar holidays
        if (month == 1 && day == 1) return "신정 (New Year's Day)";
        if (month == 3 && day == 1) return "삼일절 (Independence Movement Day)";
        if (month == 5 && day == 5) return "어린이날 (Children's Day)";
        if (month == 6 && day == 6) return "현충일 (Memorial Day)";
        if (month == 8 && day == 15) return "광복절 (Liberation Day)";
        if (month == 10 && day == 3) return "개천절 (National Foundation Day)";
        if (month == 10 && day == 9) return "한글날 (Hangul Day)";
        if (month == 12 && day == 25) return "크리스마스 (Christmas)";

        return "";
    }

    // -----------------------------------------------------------------------
    // MCP Tools
    // -----------------------------------------------------------------------

    @McpTool(description = "현재 날짜와 시간을 반환합니다. 형식: YYYY-MM-DD HH:MM:SS TZ")
    public String currentDatetime(
        @McpToolParam(description = "IANA 타임존 이름 (예: 'Asia/Seoul', 'UTC', 'US/Pacific'). 기본값: Asia/Seoul", required = false)
        String timezone
    ) {
        String tz = (timezone == null || timezone.isBlank()) ? DEFAULT_TZ : timezone;
        try {
            ZoneId zone = ZoneId.of(tz);
            ZonedDateTime now = ZonedDateTime.now(zone);
            String result = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
            log.info("currentDatetime({}): {}", tz, result);
            return result;
        } catch (Exception e) {
            return "Error: Unknown timezone '" + tz + "'. Please use a valid timezone name like 'UTC', 'US/Pacific', or 'Europe/London'.";
        }
    }

    @McpTool(description = "두 타임스탬프 간의 시간 차이를 계산합니다. 타임스탬프 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'")
    public Map<String, Object> timeDifference(
        @McpToolParam(description = "첫 번째 타임스탬프 (이른 시간 기준), 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'", required = true)
        String timestamp1,
        @McpToolParam(description = "두 번째 타임스탬프 (늦은 시간 기준), 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'", required = true)
        String timestamp2,
        @McpToolParam(description = "결과 단위: 'auto'(기본값), 'seconds', 'minutes', 'hours', 'days'", required = false)
        String unit,
        @McpToolParam(description = "타임존 이름 (기본값: Asia/Seoul)", required = false)
        String timezone
    ) {
        String tz = (timezone == null || timezone.isBlank()) ? DEFAULT_TZ : timezone;
        String u = (unit == null || unit.isBlank()) ? "auto" : unit;
        Map<String, Object> result = new HashMap<>();
        try {
            ZonedDateTime dt1 = parseStandardTimestamp(timestamp1, tz);
            ZonedDateTime dt2 = parseStandardTimestamp(timestamp2, tz);

            long totalSeconds = dt2.toEpochSecond() - dt1.toEpochSecond();
            boolean isNegative = totalSeconds < 0;
            long absSeconds = Math.abs(totalSeconds);

            String formatted = formatTimedelta(absSeconds);
            if (isNegative) formatted = "-" + formatted;

            result.put("seconds", (double) totalSeconds);
            result.put("formatted", formatted);
            result.put("is_negative", isNegative);

            if (!"auto".equals(u)) {
                double divisor = switch (u) {
                    case "seconds" -> 1.0;
                    case "minutes" -> 60.0;
                    case "hours" -> 3600.0;
                    case "days" -> 86400.0;
                    default -> throw new IllegalArgumentException("Invalid unit: " + u);
                };
                result.put("requested_unit", totalSeconds / divisor);
            }

            log.info("timeDifference({}, {}): {}s", timestamp1, timestamp2, totalSeconds);
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("seconds", 0.0);
            result.put("formatted", "Error parsing timestamps");
            result.put("is_negative", false);
        }
        return result;
    }

    @McpTool(description = "주어진 타임스탬프로부터 현재까지 경과된 시간을 계산합니다. 타임스탬프 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'")
    public Map<String, Object> timeSince(
        @McpToolParam(description = "과거 타임스탬프, 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'", required = true)
        String timestamp,
        @McpToolParam(description = "타임존 이름 (기본값: Asia/Seoul)", required = false)
        String timezone
    ) {
        String tz = (timezone == null || timezone.isBlank()) ? DEFAULT_TZ : timezone;
        Map<String, Object> result = new HashMap<>();
        try {
            ZoneId zone = ZoneId.of(tz);
            ZonedDateTime now = ZonedDateTime.now(zone);
            String nowStr = now.format(DATETIME_FMT);

            Map<String, Object> diff = timeDifference(timestamp, nowStr, "auto", tz);
            if (diff.containsKey("error")) {
                result.put("error", diff.get("error"));
                result.put("seconds", 0.0);
                result.put("formatted", "Error calculating time since");
                result.put("context", "unknown");
                return result;
            }

            double seconds = (double) diff.get("seconds");
            long absSeconds = Math.abs((long) seconds);

            ZonedDateTime dt = parseStandardTimestamp(timestamp, tz);

            String context;
            if (seconds < 0) {
                context = "in the future";
            } else if (absSeconds < 60) {
                context = "just now";
            } else if (absSeconds < 3600) {
                context = "earlier";
            } else if (absSeconds < 86400) {
                context = dt.toLocalDate().equals(now.toLocalDate()) ? "earlier today" : "yesterday";
            } else if (absSeconds < 172800) {
                context = "yesterday";
            } else if (absSeconds < 604800) {
                context = "this week";
            } else if (absSeconds < 2592000) {
                context = "this month";
            } else {
                context = "a while ago";
            }

            String formatted = diff.get("formatted") + (seconds >= 0 ? " ago" : " from now");

            result.put("seconds", seconds);
            result.put("formatted", formatted);
            result.put("context", context);
            log.info("timeSince({}): {}s, context={}", timestamp, seconds, context);
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("seconds", 0.0);
            result.put("formatted", "Error calculating time since");
            result.put("context", "unknown");
        }
        return result;
    }

    @McpTool(description = "타임스탬프를 파싱하여 ISO, Unix, 사람이 읽기 좋은 형식 등 다양한 형식으로 변환합니다.")
    public Map<String, Object> parseTimestamp(
        @McpToolParam(description = "변환할 타임스탬프, 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'", required = true)
        String timestamp,
        @McpToolParam(description = "입력 타임존 (null이면 target_timezone 사용)", required = false)
        String sourceTimezone,
        @McpToolParam(description = "출력 타임존 (기본값: Asia/Seoul)", required = false)
        String targetTimezone
    ) {
        String tgtTz = (targetTimezone == null || targetTimezone.isBlank()) ? DEFAULT_TZ : targetTimezone;
        String srcTz = (sourceTimezone == null || sourceTimezone.isBlank()) ? tgtTz : sourceTimezone;
        Map<String, Object> result = new HashMap<>();
        try {
            ZonedDateTime dt = parseStandardTimestamp(timestamp, srcTz);

            if (!srcTz.equals(tgtTz)) {
                dt = dt.withZoneSameInstant(ZoneId.of(tgtTz));
            }

            result.put("iso", dt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            result.put("unix", String.valueOf(dt.toEpochSecond()));
            result.put("human", dt.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy 'at' hh:mm a z", java.util.Locale.ENGLISH)));
            result.put("timezone", tgtTz);
            result.put("day_of_week", dt.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH));
            result.put("date", dt.format(DATE_FMT));
            result.put("time", dt.format(DateTimeFormatter.ofPattern("HH:mm:ss")));

            log.info("parseTimestamp({}): {}", timestamp, result.get("iso"));
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("iso", "");
            result.put("unix", "");
            result.put("human", "Error parsing timestamp");
            result.put("timezone", tgtTz);
            result.put("day_of_week", "");
            result.put("date", "");
            result.put("time", "");
        }
        return result;
    }

    @McpTool(description = "타임스탬프에 지정한 기간을 더하거나 뺍니다. 타임스탬프 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'")
    public Map<String, Object> addTime(
        @McpToolParam(description = "시작 타임스탬프, 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'", required = true)
        String timestamp,
        @McpToolParam(description = "추가할 양 (음수이면 빼기)", required = true)
        double duration,
        @McpToolParam(description = "단위: 'seconds', 'minutes', 'hours', 'days', 'weeks'", required = true)
        String unit,
        @McpToolParam(description = "타임존 이름 (기본값: Asia/Seoul)", required = false)
        String timezone
    ) {
        String tz = (timezone == null || timezone.isBlank()) ? DEFAULT_TZ : timezone;
        Map<String, Object> result = new HashMap<>();
        try {
            ZoneId zone = ZoneId.of(tz);
            ZonedDateTime dt = parseStandardTimestamp(timestamp, tz);
            boolean dateOnly = isDateOnly(timestamp);

            ZonedDateTime resultDt = switch (unit) {
                case "seconds" -> dt.plusSeconds((long) duration);
                case "minutes" -> dt.plusMinutes((long) duration);
                case "hours"   -> dt.plusHours((long) duration);
                case "days"    -> dt.plusDays((long) duration);
                case "weeks"   -> dt.plusWeeks((long) duration);
                default -> throw new IllegalArgumentException("Invalid unit: " + unit + ". Must be seconds/minutes/hours/days/weeks");
            };

            ZonedDateTime now = ZonedDateTime.now(zone);
            long daysDiff = resultDt.toLocalDate().toEpochDay() - now.toLocalDate().toEpochDay();

            String dayDesc;
            if (daysDiff == 0) dayDesc = "today";
            else if (daysDiff == 1) dayDesc = "tomorrow";
            else if (daysDiff == -1) dayDesc = "yesterday";
            else if (daysDiff > 1 && daysDiff <= 7) dayDesc = "next " + resultDt.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
            else if (daysDiff < -1 && daysDiff >= -7) dayDesc = "last " + resultDt.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
            else dayDesc = resultDt.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy", java.util.Locale.ENGLISH));

            String timeDesc = resultDt.format(DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.ENGLISH));
            String description = dateOnly ? dayDesc : (dayDesc + " at " + timeDesc);

            String resultStr = dateOnly
                ? resultDt.format(DATE_FMT)
                : resultDt.format(DATETIME_FMT);

            result.put("result", resultStr);
            result.put("iso", resultDt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            result.put("description", description);

            log.info("addTime({}, {} {}): {}", timestamp, duration, unit, resultStr);
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("result", "Error adding time");
            result.put("iso", "");
            result.put("description", "Error calculating result");
        }
        return result;
    }

    @McpTool(description = "타임스탬프에 대한 컨텍스트 정보를 제공합니다: 시간대, 요일, 주말 여부, 한국 공휴일 여부, 업무 시간 여부 등")
    public Map<String, Object> timestampContext(
        @McpToolParam(description = "분석할 타임스탬프, 형식: 'YYYY-MM-DD HH:MM:SS' 또는 'YYYY-MM-DD'", required = true)
        String timestamp,
        @McpToolParam(description = "타임존 이름 (기본값: Asia/Seoul)", required = false)
        String timezone
    ) {
        String tz = (timezone == null || timezone.isBlank()) ? DEFAULT_TZ : timezone;
        Map<String, Object> result = new HashMap<>();
        try {
            ZoneId zone = ZoneId.of(tz);
            ZonedDateTime dt = parseStandardTimestamp(timestamp, tz);
            ZonedDateTime now = ZonedDateTime.now(zone);

            int hour = dt.getHour();

            // Time of day
            String timeOfDay;
            if (hour >= 5 && hour < 9) timeOfDay = "early_morning";
            else if (hour >= 9 && hour < 12) timeOfDay = "morning";
            else if (hour >= 12 && hour < 17) timeOfDay = "afternoon";
            else if (hour >= 17 && hour < 21) timeOfDay = "evening";
            else timeOfDay = "late_night";

            String dayOfWeek = dt.getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
            boolean isWeekend = dt.getDayOfWeek() == DayOfWeek.SATURDAY || dt.getDayOfWeek() == DayOfWeek.SUNDAY;

            // Korean holiday check (fixed solar holidays only)
            String holidayName = getKoreanHolidayName(dt.toLocalDate());
            boolean isHoliday = !holidayName.isEmpty();

            boolean isBusinessHours = !isWeekend && !isHoliday && hour >= 9 && hour < 17;
            boolean isOffDay = isWeekend || isHoliday;

            // Typical activity
            String typicalActivity;
            if (hour >= 12 && hour < 13) typicalActivity = "lunch_time";
            else if (hour >= 19 && hour < 21) typicalActivity = "dinner_time";
            else if (hour >= 22 || hour < 6) typicalActivity = "sleeping_time";
            else if (isOffDay) typicalActivity = "leisure_time";
            else if ((hour >= 6 && hour < 9) || (hour >= 17 && hour < 19)) typicalActivity = "commute_time";
            else typicalActivity = isBusinessHours ? "work_time" : "leisure_time";

            // Relative day
            long daysDiff = dt.toLocalDate().toEpochDay() - now.toLocalDate().toEpochDay();
            String relativeDay;
            if (daysDiff == 0) relativeDay = "today";
            else if (daysDiff == -1) relativeDay = "yesterday";
            else if (daysDiff == 1) relativeDay = "tomorrow";
            else relativeDay = "not_applicable";

            result.put("time_of_day", timeOfDay);
            result.put("day_of_week", dayOfWeek);
            result.put("is_weekend", isWeekend);
            result.put("is_holiday", isHoliday);
            result.put("holiday_name", holidayName);
            result.put("is_business_hours", isBusinessHours);
            result.put("hour_24", hour);
            result.put("typical_activity", typicalActivity);
            result.put("relative_day", relativeDay);

            log.info("timestampContext({}): {}, {}", timestamp, timeOfDay, typicalActivity);
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("time_of_day", "unknown");
            result.put("day_of_week", "");
            result.put("is_weekend", false);
            result.put("is_holiday", false);
            result.put("holiday_name", "");
            result.put("is_business_hours", false);
            result.put("hour_24", 0);
            result.put("typical_activity", "unknown");
            result.put("relative_day", "not_processed");
        }
        return result;
    }

    @McpTool(description = "초 단위 기간을 사람이 읽기 좋은 텍스트로 포맷합니다.")
    public String formatDuration(
        @McpToolParam(description = "초 단위 기간 (음수 가능)", required = true)
        double seconds,
        @McpToolParam(description = "포맷 스타일: 'full'(기본값, '2 hours, 30 minutes'), 'compact'('2h 30m'), 'minimal'('2:30:15')", required = false)
        String style
    ) {
        String s = (style == null || style.isBlank()) ? "full" : style;
        try {
            boolean isNegative = seconds < 0;
            long absSeconds = Math.abs((long) seconds);

            long days = absSeconds / 86400;
            long hours = (absSeconds % 86400) / 3600;
            long minutes = (absSeconds % 3600) / 60;
            long secs = absSeconds % 60;

            String result = switch (s) {
                case "full" -> {
                    StringBuilder sb = new StringBuilder();
                    if (days > 0) sb.append(days).append(days == 1 ? " day" : " days");
                    if (hours > 0) { if (sb.length() > 0) sb.append(", "); sb.append(hours).append(hours == 1 ? " hour" : " hours"); }
                    if (minutes > 0) { if (sb.length() > 0) sb.append(", "); sb.append(minutes).append(minutes == 1 ? " minute" : " minutes"); }
                    if (secs > 0 || sb.length() == 0) { if (sb.length() > 0) sb.append(", "); sb.append(secs).append(secs == 1 ? " second" : " seconds"); }
                    yield sb.toString();
                }
                case "compact" -> {
                    StringBuilder sb = new StringBuilder();
                    if (days > 0) sb.append(days).append("d");
                    if (hours > 0) { if (sb.length() > 0) sb.append(" "); sb.append(hours).append("h"); }
                    if (minutes > 0) { if (sb.length() > 0) sb.append(" "); sb.append(minutes).append("m"); }
                    if (secs > 0 || sb.length() == 0) { if (sb.length() > 0) sb.append(" "); sb.append(secs).append("s"); }
                    yield sb.toString();
                }
                case "minimal" -> {
                    if (days > 0) yield String.format("%d:%02d:%02d:%02d", days, hours, minutes, secs);
                    else if (hours > 0) yield String.format("%d:%02d:%02d", hours, minutes, secs);
                    else yield String.format("%d:%02d", minutes, secs);
                }
                default -> throw new IllegalArgumentException("Invalid style: " + s + ". Must be 'full', 'compact', or 'minimal'");
            };

            log.info("formatDuration({}, {}): {}", seconds, s, result);
            return isNegative ? ("-" + result) : result;
        } catch (Exception e) {
            return "Error: Invalid input. " + e.getMessage();
        }
    }
}
