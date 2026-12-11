package com.example.booking.repository;

import com.example.booking.entity.Appointment;
import com.example.booking.entity.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Two periods overlap when each one starts before the other ends. */
    @Query("""
            select a from Appointment a
            where a.provider.id = :providerId and a.status in :statuses
              and a.startAt < :end and a.endAt > :start
            """)
    List<Appointment> findOverlapping(@Param("providerId") Long providerId,
                                      @Param("start") Instant start,
                                      @Param("end") Instant end,
                                      @Param("statuses") Collection<Status> statuses);

    List<Appointment> findByCustomerIdOrderByStartAtDesc(Long customerId);

    List<Appointment> findByProviderIdOrderByStartAtDesc(Long providerId);

    List<Appointment> findByStatusAndReminderSentFalseAndStartAtBetween(Status status, Instant from, Instant to);

    List<Appointment> findByStartAtGreaterThanEqualAndStartAtLessThan(Instant from, Instant to);
}
