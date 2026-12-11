package com.example.booking.service;

import com.example.booking.config.AppProperties;
import com.example.booking.dto.Dtos.Utilization;
import com.example.booking.entity.*;
import com.example.booking.exception.ApiException;
import com.example.booking.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final ProviderRepository providers;
    private final AppointmentRepository appointments;
    private final AppProperties props;

    /** Utilization = confirmed and completed minutes / scheduled working minutes. */
    @Transactional(readOnly = true)
    public List<Utilization> utilization(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > 366) {
            throw ApiException.bad("Choose a date range of at most one year");
        }
        var inRange = appointments.findByStartAtGreaterThanEqualAndStartAtLessThan(
                from.atStartOfDay(props.zone()).toInstant(),
                to.plusDays(1).atStartOfDay(props.zone()).toInstant());

        return providers.findAll().stream().map(p -> {
            long working = from.datesUntil(to.plusDays(1))
                    .filter(d -> !p.getUnavailableDates().contains(d))
                    .flatMap(d -> SlotGenerator.freeMinutes(p, d.getDayOfWeek()).stream())
                    .mapToLong(f -> f[1] - f[0]).sum();
            var own = inRange.stream().filter(a -> a.getProvider().getId().equals(p.getId())).toList();
            long booked = own.stream()
                    .filter(a -> a.getStatus() == Status.CONFIRMED || a.getStatus() == Status.COMPLETED)
                    .mapToLong(a -> Duration.between(a.getStartAt(), a.getEndAt()).toMinutes()).sum();
            long cancelled = own.stream().filter(a -> a.getStatus() == Status.CANCELLED).count();
            double percent = working == 0 ? 0 : Math.round(booked * 1000.0 / working) / 10.0;
            return new Utilization(p.getId(), p.getUser().getName(), own.size(), cancelled,
                    booked, working, percent);
        }).toList();
    }
}
