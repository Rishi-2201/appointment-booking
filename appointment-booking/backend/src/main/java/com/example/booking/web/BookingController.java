package com.example.booking.web;

import com.example.booking.dto.Dtos.*;
import com.example.booking.service.BookingService;
import com.example.booking.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookings;
    private final ReportService reports;

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDto create(@Valid @RequestBody BookingRequest r) { return bookings.create(r); }

    @GetMapping("/bookings/{id}")
    public BookingDto get(@PathVariable Long id) { return bookings.get(id); }

    @GetMapping("/me/bookings")
    public List<BookingDto> mine(@RequestParam(defaultValue = "all") String scope) {
        return bookings.mine(scope);
    }

    @PatchMapping("/bookings/{id}/status")
    public BookingDto status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return bookings.changeStatus(id, r.status());
    }

    @PutMapping("/bookings/{id}/reschedule")
    public BookingDto reschedule(@PathVariable Long id, @Valid @RequestBody RescheduleRequest r) {
        return bookings.reschedule(id, r.start());
    }

    @PostMapping("/waitlist")
    @ResponseStatus(HttpStatus.CREATED)
    public WaitlistDto join(@Valid @RequestBody BookingRequest r) { return bookings.joinWaitlist(r); }

    @GetMapping("/me/waitlist")
    public List<WaitlistDto> waitlist() { return bookings.myWaitlist(); }

    @GetMapping("/reports/utilization")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Utilization> utilization(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.utilization(from, to);
    }
}
