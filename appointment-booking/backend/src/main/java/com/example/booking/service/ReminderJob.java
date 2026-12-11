package com.example.booking.service;

import com.example.booking.entity.Appointment;
import com.example.booking.entity.Status;
import com.example.booking.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;

/** Writes reminders to the log. Replace the log line with JavaMailSender to send real email. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderJob {
    private final AppointmentRepository appointments;
    private final Clock clock;

    @Value("${app.reminder-hours}") private long hours;

    @Scheduled(fixedDelay = 300_000, initialDelay = 10_000)
    @Transactional
    public void sendReminders() {
        Instant now = clock.instant();
        for (Appointment a : appointments.findByStatusAndReminderSentFalseAndStartAtBetween(
                Status.CONFIRMED, now, now.plus(Duration.ofHours(hours)))) {
            log.info("REMINDER to {}: {} at {} (UTC)", a.getCustomer().getEmail(),
                    a.getService().getName(), a.getStartAt());
            a.setReminderSent(true);
        }
    }
}
