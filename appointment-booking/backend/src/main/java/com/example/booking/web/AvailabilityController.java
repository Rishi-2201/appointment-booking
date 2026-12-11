package com.example.booking.web;

import com.example.booking.config.AppProperties;
import com.example.booking.dto.Dtos.*;
import com.example.booking.service.AvailabilityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AvailabilityController {
    private final AvailabilityService availability;
    private final AppProperties props;

    @GetMapping("/availability")
    public List<Slot> slots(@RequestParam Long providerId, @RequestParam Long serviceId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return availability.slots(providerId, serviceId, date);
    }

    @GetMapping("/providers/{id}/availability")
    @PreAuthorize("hasAnyRole('PROVIDER','ADMIN')")
    public Schedule schedule(@PathVariable Long id) { return availability.schedule(id); }

    @PutMapping("/providers/{id}/availability")
    @PreAuthorize("hasAnyRole('PROVIDER','ADMIN')")
    public Schedule setSchedule(@PathVariable Long id, @Valid @RequestBody Schedule s) {
        return availability.setSchedule(id, s);
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of("zone", props.zone().getId(), "cutoffHours", props.cutoffHours());
    }
}
