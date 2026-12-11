package com.example.booking.service;

import com.example.booking.entity.Provider;
import com.example.booking.entity.TimeRange;
import java.time.*;
import java.util.*;

/** Pure slot maths: working hours minus breaks, cut into pieces as long as the service. */
public final class SlotGenerator {
    private SlotGenerator() {}

    public record Period(Instant start, Instant end) {}

    public static List<Period> generate(Provider p, LocalDate date, int minutes, ZoneId zone) {
        if (p.getUnavailableDates().contains(date)) return List.of();

        List<Period> result = new ArrayList<>();
        for (int[] free : freeMinutes(p, date.getDayOfWeek())) {
            for (int m = free[0]; m + minutes <= free[1]; m += minutes) {
                Instant start = date.atTime(LocalTime.ofSecondOfDay(m * 60L)).atZone(zone).toInstant();
                result.add(new Period(start, start.plus(Duration.ofMinutes(minutes))));
            }
        }
        return result;
    }

    /** Free [from, to) intervals of a weekday, in minutes after midnight. */
    public static List<int[]> freeMinutes(Provider p, DayOfWeek day) {
        List<int[]> free = new ArrayList<>();
        p.getWorkingHours().stream()
                .filter(w -> w.getDayOfWeek() == day)
                .sorted(Comparator.comparing(TimeRange::getStartTime))
                .forEach(w -> free.add(new int[]{minute(w.getStartTime()), minute(w.getEndTime())}));

        for (TimeRange b : p.getBreaks()) {
            if (b.getDayOfWeek() != day) continue;
            int from = minute(b.getStartTime()), to = minute(b.getEndTime());
            List<int[]> next = new ArrayList<>();
            for (int[] f : free) {
                if (to <= f[0] || from >= f[1]) { next.add(f); continue; }
                if (from > f[0]) next.add(new int[]{f[0], from});
                if (to < f[1]) next.add(new int[]{to, f[1]});
            }
            free.clear();
            free.addAll(next);
        }
        free.sort(Comparator.comparingInt(f -> f[0]));
        return free;
    }

    private static int minute(LocalTime t) { return t.toSecondOfDay() / 60; }
}
