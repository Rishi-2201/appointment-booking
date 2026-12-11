package com.example.booking.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppProperties {
    @Value("${app.business-zone}") private String zone;
    @Value("${app.cancellation-cutoff-hours}") private long cutoffHours;

    public ZoneId zone() { return ZoneId.of(zone); }
    public long cutoffHours() { return cutoffHours; }

    @Bean
    Clock clock() { return Clock.systemUTC(); }
}
