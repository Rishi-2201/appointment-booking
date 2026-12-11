package com.example.booking.dto;

import com.example.booking.entity.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Set;

/** Request and response bodies. Entities are never returned directly. */
public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(@NotBlank @Size(max = 100) String name,
                                  @NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 72) String password) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, Long userId, String name, Role role, Long providerId) {}

    public record ServiceRequest(@NotBlank @Size(max = 100) String name,
                                 @Size(max = 500) String description,
                                 @Min(5) @Max(480) int durationMinutes,
                                 @NotNull @DecimalMin("0.0") BigDecimal price) {}
    public record ServiceDto(Long id, String name, String description, int durationMinutes, BigDecimal price) {
        public static ServiceDto of(ServiceOffering s) {
            return new ServiceDto(s.getId(), s.getName(), s.getDescription(), s.getDurationMinutes(), s.getPrice());
        }
    }

    public record ProviderRequest(@NotBlank String name, @NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 72) String password,
                                  @NotBlank String title, String bio, Set<Long> serviceIds) {}
    public record ServiceIds(@NotNull Set<Long> serviceIds) {}
    public record ProviderDto(Long id, String name, String title, String bio, List<ServiceDto> services) {
        public static ProviderDto of(Provider p) {
            return new ProviderDto(p.getId(), p.getUser().getName(), p.getTitle(), p.getBio(),
                    p.getServices().stream().filter(ServiceOffering::isActive).map(ServiceDto::of).toList());
        }
    }

    public record Range(@NotNull DayOfWeek dayOfWeek, @NotNull LocalTime startTime, @NotNull LocalTime endTime) {}
    public record Schedule(@NotNull List<@Valid Range> workingHours,
                           @NotNull List<@Valid Range> breaks,
                           @NotNull Set<LocalDate> unavailableDates) {}

    public record Slot(Instant start, Instant end, boolean available) {}

    public record BookingRequest(@NotNull Long providerId, @NotNull Long serviceId,
                                 @NotNull Instant start, @Size(max = 500) String notes) {}
    public record RescheduleRequest(@NotNull Instant start) {}
    public record StatusRequest(@NotNull Status status) {}
    public record BookingDto(Long id, Long providerId, String providerName, Long serviceId, String serviceName,
                             String customerName, Instant start, Instant end, Status status,
                             BigDecimal price, String notes) {
        public static BookingDto of(Appointment a) {
            return new BookingDto(a.getId(), a.getProvider().getId(), a.getProvider().getUser().getName(),
                    a.getService().getId(), a.getService().getName(), a.getCustomer().getName(),
                    a.getStartAt(), a.getEndAt(), a.getStatus(), a.getPrice(), a.getNotes());
        }
    }

    public record WaitlistDto(Long id, String providerName, String serviceName, Instant start, boolean slotOpen) {
        public static WaitlistDto of(WaitlistEntry w) {
            return new WaitlistDto(w.getId(), w.getProvider().getUser().getName(), w.getService().getName(),
                    w.getStartAt(), w.isNotified());
        }
    }

    public record Utilization(Long providerId, String providerName, long appointments, long cancelled,
                              long bookedMinutes, long workingMinutes, double utilizationPercent) {}
}
