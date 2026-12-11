package com.example.booking.repository;

import com.example.booking.entity.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {
    List<WaitlistEntry> findByCustomerIdOrderByStartAt(Long customerId);

    boolean existsByCustomerIdAndProviderIdAndStartAt(Long customerId, Long providerId, Instant startAt);

    /** Entries whose wanted period overlaps a freed period. */
    List<WaitlistEntry> findByProviderIdAndNotifiedFalseAndStartAtLessThanAndEndAtGreaterThan(
            Long providerId, Instant end, Instant start);
}
