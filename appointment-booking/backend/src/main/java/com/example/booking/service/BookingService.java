package com.example.booking.service;

import com.example.booking.config.AppProperties;
import com.example.booking.dto.Dtos.*;
import com.example.booking.entity.*;
import com.example.booking.exception.ApiException;
import com.example.booking.repository.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.List;

/**
 * Double-booking protection: every write that takes a slot first locks the provider row
 * (SELECT ... FOR UPDATE), then re-checks availability inside the same transaction.
 * READ_COMMITTED makes the re-check see bookings committed while we waited for the lock.
 */
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class BookingService {
    static final String TAKEN = "Sorry, this slot has just been taken or is no longer available. Please choose another time.";

    private final AppointmentRepository appointments;
    private final ProviderRepository providers;
    private final WaitlistRepository waitlist;
    private final AvailabilityService availability;
    private final CurrentUser currentUser;
    private final AppProperties props;
    private final Clock clock;
    private final EntityManager entityManager;

    public BookingDto create(BookingRequest r) {
        User customer = requireCustomer();
        Provider provider = lock(r.providerId());
        ServiceOffering service = availability.serviceOf(provider, r.serviceId());
        requireFree(provider, service, r.start(), null);

        Appointment a = new Appointment();
        a.setCustomer(customer);
        a.setProvider(provider);
        a.setService(service);
        a.setStartAt(r.start());
        a.setEndAt(r.start().plus(Duration.ofMinutes(service.getDurationMinutes())));
        a.setPrice(service.getPrice());
        a.setNotes(r.notes());
        return BookingDto.of(appointments.save(a));
    }

    @Transactional(readOnly = true)
    public BookingDto get(Long id) {
        return BookingDto.of(visible(id, currentUser.get()));
    }

    /** Customers see their own bookings, providers see bookings made with them. */
    @Transactional(readOnly = true)
    public List<BookingDto> mine(String scope) {
        User user = currentUser.get();
        List<Appointment> list = user.getRole() == Role.PROVIDER
                ? providers.findByUserId(user.getId())
                    .map(p -> appointments.findByProviderIdOrderByStartAtDesc(p.getId())).orElse(List.of())
                : appointments.findByCustomerIdOrderByStartAtDesc(user.getId());
        Instant now = clock.instant();
        return list.stream()
                .filter(a -> switch (scope) {
                    case "upcoming" -> a.getEndAt().isAfter(now);
                    case "past" -> !a.getEndAt().isAfter(now);
                    default -> true;
                })
                .map(BookingDto::of).toList();
    }

    public BookingDto changeStatus(Long id, Status target) {
        User user = currentUser.get();
        Appointment a = visible(id, user);
        lock(a.getProvider().getId());
        entityManager.refresh(a);             // may have changed while we waited for the lock
        Status from = a.getStatus();

        boolean allowed = switch (target) {
            case CONFIRMED -> from == Status.PENDING;
            case COMPLETED -> from == Status.CONFIRMED;
            case CANCELLED -> from == Status.PENDING || from == Status.CONFIRMED;
            case PENDING -> false;
        };
        if (!allowed) throw ApiException.conflict("Cannot change " + from + " to " + target);

        if (user.getRole() == Role.CUSTOMER) {
            if (target != Status.CANCELLED) throw ApiException.forbidden();
            requireBeforeCutoff(a);
        }
        if (target == Status.CONFIRMED) {
            if (!a.getStartAt().isAfter(clock.instant())) {
                throw ApiException.conflict("This appointment time has already passed");
            }
            boolean clash = appointments.findOverlapping(a.getProvider().getId(), a.getStartAt(),
                    a.getEndAt(), List.of(Status.CONFIRMED)).stream().anyMatch(o -> !o.getId().equals(id));
            if (clash) throw ApiException.conflict("Provider already has a confirmed appointment then");
        }
        if (target == Status.COMPLETED && a.getEndAt().isAfter(clock.instant())) {
            throw ApiException.conflict("An appointment can be completed only after it ends");
        }

        a.setStatus(target);
        if (target == Status.CANCELLED) notifyWaitlist(a.getProvider().getId(), a.getStartAt(), a.getEndAt());
        return BookingDto.of(a);
    }

    public BookingDto reschedule(Long id, Instant newStart) {
        User user = requireCustomer();
        Appointment a = visible(id, user);
        Provider provider = lock(a.getProvider().getId());
        entityManager.refresh(a);
        if (a.getStatus() != Status.PENDING && a.getStatus() != Status.CONFIRMED) {
            throw ApiException.conflict("Only pending or confirmed bookings can be rescheduled");
        }
        requireBeforeCutoff(a);
        ServiceOffering service = availability.serviceOf(provider, a.getService().getId());
        requireFree(provider, service, newStart, a.getId());

        Instant oldStart = a.getStartAt(), oldEnd = a.getEndAt();
        a.setStartAt(newStart);
        a.setEndAt(newStart.plus(Duration.ofMinutes(service.getDurationMinutes())));
        a.setStatus(Status.PENDING);          // provider confirms the new time
        a.setReminderSent(false);
        appointments.saveAndFlush(a);
        notifyWaitlist(provider.getId(), oldStart, oldEnd);
        return BookingDto.of(a);
    }

    public WaitlistDto joinWaitlist(BookingRequest r) {
        User customer = requireCustomer();
        Provider provider = lock(r.providerId());
        ServiceOffering service = availability.serviceOf(provider, r.serviceId());
        LocalDate date = LocalDate.ofInstant(r.start(), props.zone());
        boolean full = availability.slotsFor(provider, service, date, null).stream()
                .anyMatch(s -> s.start().equals(r.start()) && !s.available());
        if (!full) throw ApiException.conflict("This slot is not full, so there is nothing to wait for");
        if (waitlist.existsByCustomerIdAndProviderIdAndStartAt(customer.getId(), provider.getId(), r.start())) {
            throw ApiException.conflict("You are already on the waitlist for this slot");
        }
        WaitlistEntry w = new WaitlistEntry();
        w.setCustomer(customer);
        w.setProvider(provider);
        w.setService(service);
        w.setStartAt(r.start());
        w.setEndAt(r.start().plus(Duration.ofMinutes(service.getDurationMinutes())));
        return WaitlistDto.of(waitlist.save(w));
    }

    @Transactional(readOnly = true)
    public List<WaitlistDto> myWaitlist() {
        return waitlist.findByCustomerIdOrderByStartAt(currentUser.get().getId()).stream()
                .map(WaitlistDto::of).toList();
    }

    private void notifyWaitlist(Long providerId, Instant start, Instant end) {
        waitlist.findByProviderIdAndNotifiedFalseAndStartAtLessThanAndEndAtGreaterThan(providerId, end, start)
                .forEach(w -> w.setNotified(true));
    }

    private void requireFree(Provider p, ServiceOffering s, Instant start, Long ignoreId) {
        LocalDate date = LocalDate.ofInstant(start, props.zone());
        boolean free = availability.slotsFor(p, s, date, ignoreId).stream()
                .anyMatch(x -> x.start().equals(start) && x.available());
        if (!free) throw ApiException.conflict(TAKEN);
    }

    private void requireBeforeCutoff(Appointment a) {
        Instant deadline = a.getStartAt().minus(Duration.ofHours(props.cutoffHours()));
        if (clock.instant().isAfter(deadline)) {
            throw ApiException.conflict("Changes are allowed only up to " + props.cutoffHours()
                    + " hours before the appointment");
        }
    }

    private User requireCustomer() {
        User u = currentUser.get();
        if (u.getRole() != Role.CUSTOMER) throw ApiException.forbidden();
        return u;
    }

    /** A booking that belongs to someone else is reported as "not found". */
    private Appointment visible(Long id, User user) {
        Appointment a = appointments.findById(id).orElseThrow(() -> ApiException.notFound("Booking"));
        boolean mine = switch (user.getRole()) {
            case ADMIN -> true;
            case CUSTOMER -> a.getCustomer().getId().equals(user.getId());
            case PROVIDER -> a.getProvider().getUser().getId().equals(user.getId());
        };
        if (!mine) throw ApiException.notFound("Booking");
        return a;
    }

    private Provider lock(Long providerId) {
        return providers.lockById(providerId).orElseThrow(() -> ApiException.notFound("Provider"));
    }
}
