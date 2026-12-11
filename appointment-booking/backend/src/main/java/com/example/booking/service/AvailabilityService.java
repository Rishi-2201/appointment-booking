package com.example.booking.service;

import com.example.booking.config.AppProperties;
import com.example.booking.dto.Dtos.*;
import com.example.booking.entity.*;
import com.example.booking.exception.ApiException;
import com.example.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class AvailabilityService {
    /** Statuses that occupy a slot. PENDING holds it until the provider decides. */
    static final List<Status> BLOCKING = List.of(Status.PENDING, Status.CONFIRMED, Status.COMPLETED);

    private final ProviderRepository providers;
    private final ServiceRepository services;
    private final AppointmentRepository appointments;
    private final CurrentUser currentUser;
    private final AppProperties props;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<Slot> slots(Long providerId, Long serviceId, LocalDate date) {
        Provider p = providers.findById(providerId).orElseThrow(() -> ApiException.notFound("Provider"));
        return slotsFor(p, serviceOf(p, serviceId), date, null);
    }

    ServiceOffering serviceOf(Provider p, Long serviceId) {
        ServiceOffering s = services.findById(serviceId).filter(ServiceOffering::isActive)
                .orElseThrow(() -> ApiException.notFound("Service"));
        if (p.getServices().stream().noneMatch(x -> x.getId().equals(s.getId()))) {
            throw ApiException.bad("This provider does not offer that service");
        }
        return s;
    }

    /** @param ignoreId appointment being rescheduled, which must not block itself */
    List<Slot> slotsFor(Provider p, ServiceOffering s, LocalDate date, Long ignoreId) {
        var periods = SlotGenerator.generate(p, date, s.getDurationMinutes(), props.zone());
        if (periods.isEmpty()) return List.of();

        var taken = appointments.findOverlapping(p.getId(), periods.get(0).start(),
                periods.get(periods.size() - 1).end(), BLOCKING);
        Instant now = clock.instant();
        return periods.stream()
                .filter(x -> x.start().isAfter(now))
                .map(x -> new Slot(x.start(), x.end(), taken.stream().noneMatch(a ->
                        !a.getId().equals(ignoreId)
                        && a.getStartAt().isBefore(x.end()) && a.getEndAt().isAfter(x.start()))))
                .toList();
    }

    @Transactional(readOnly = true)
    public Schedule schedule(Long providerId) {
        Provider p = owned(providerId);
        return new Schedule(toRanges(p.getWorkingHours()), toRanges(p.getBreaks()),
                new TreeSet<>(p.getUnavailableDates()));
    }

    /** Replaces the whole schedule. Existing bookings are not changed. */
    public Schedule setSchedule(Long providerId, Schedule schedule) {
        Provider p = owned(providerId);
        validate(schedule.workingHours(), "Working hours");
        validate(schedule.breaks(), "Breaks");

        p.getWorkingHours().clear();
        schedule.workingHours().forEach(r -> p.getWorkingHours().add(toEntity(r)));
        p.getBreaks().clear();
        schedule.breaks().forEach(r -> p.getBreaks().add(toEntity(r)));
        p.getUnavailableDates().clear();
        p.getUnavailableDates().addAll(schedule.unavailableDates());
        return schedule;
    }

    private Provider owned(Long providerId) {
        User user = currentUser.get();
        Provider p = providers.findById(providerId).orElseThrow(() -> ApiException.notFound("Provider"));
        if (user.getRole() != Role.ADMIN && !p.getUser().getId().equals(user.getId())) {
            throw ApiException.forbidden();
        }
        return p;
    }

    private void validate(List<Range> ranges, String label) {
        for (int i = 0; i < ranges.size(); i++) {
            Range a = ranges.get(i);
            if (!a.startTime().isBefore(a.endTime())) {
                throw ApiException.bad(label + ": start time must be before end time");
            }
            for (int j = i + 1; j < ranges.size(); j++) {
                Range b = ranges.get(j);
                if (a.dayOfWeek() == b.dayOfWeek()
                        && a.startTime().isBefore(b.endTime()) && b.startTime().isBefore(a.endTime())) {
                    throw ApiException.bad(label + " overlap on " + a.dayOfWeek());
                }
            }
        }
    }

    private static TimeRange toEntity(Range r) {
        return new TimeRange(r.dayOfWeek(), r.startTime(), r.endTime());
    }

    private static List<Range> toRanges(Set<TimeRange> set) {
        return set.stream()
                .sorted(Comparator.comparing(TimeRange::getDayOfWeek).thenComparing(TimeRange::getStartTime))
                .map(t -> new Range(t.getDayOfWeek(), t.getStartTime(), t.getEndTime()))
                .toList();
    }
}
