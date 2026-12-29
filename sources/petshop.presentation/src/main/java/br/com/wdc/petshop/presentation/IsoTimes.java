package br.com.wdc.petshop.presentation;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * The days, moments and times as the actions' contract writes them, in ISO ({@code 2026-12-29},
 * {@code 2026-12-29T09:30}, {@code 09:30}), read into the JDK's types: a presenter compares and computes over these,
 * never over the texts; and a time as a person types it. The address, the form data and the scopes carry the types
 * themselves (framework ADR 0131).
 */
public final class IsoTimes {

    /** A time typed: {@code 09:30}, {@code 9:30}, {@code 0930}, {@code 930}. */
    private static final Pattern TYPED_TIME = Pattern.compile("(\\d{1,2}):?(\\d{2})");

    /** A moment of the actions' contract: to the minute. */
    private static final DateTimeFormatter CONTRACT_MOMENT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private IsoTimes() {
    }

    /** A day, {@code YYYY-MM-DD}; {@code null} when it is none, or no real day ({@code 2026-13-45}). */
    public static LocalDate day(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.strip());
        } catch (DateTimeException wrong) {
            return null;
        }
    }

    /** A moment, {@code YYYY-MM-DDTHH:MM}, seconds maybe; {@code null} when it is none. */
    public static LocalDateTime moment(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.strip());
        } catch (DateTimeException wrong) {
            return null;
        }
    }

    /** A time of the day, {@code HH:MM}, seconds maybe; {@code null} when it is none. */
    public static LocalTime time(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(text.strip());
        } catch (DateTimeException wrong) {
            return null;
        }
    }

    /** A moment as the actions' contract writes it, to the minute: {@code 2026-12-29T09:30}. */
    public static String contractMoment(LocalDateTime moment) {
        return moment == null ? null : moment.format(CONTRACT_MOMENT);
    }

    /** The minutes from midnight of a time. */
    public static int minuteOf(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    /** The minutes from midnight of a moment's text ({@code 2026-12-29T09:30} is 570). */
    public static int minuteOf(String moment) {
        return minuteOf(moment(moment).toLocalTime());
    }

    /**
     * A time as a person types it ({@code 09:30}, {@code 9:30}, {@code 0930}, {@code 930}); {@code null} when it is
     * none ({@code 12345}, {@code 09:5}, {@code 24:00}).
     */
    public static LocalTime typedTime(String text) {
        var matcher = TYPED_TIME.matcher(text == null ? "" : text.strip());
        if (!matcher.matches()) {
            return null;
        }
        var hours = Integer.parseInt(matcher.group(1));
        var minutes = Integer.parseInt(matcher.group(2));
        return hours < 24 && minutes < 60 ? LocalTime.of(hours, minutes) : null;
    }
}
