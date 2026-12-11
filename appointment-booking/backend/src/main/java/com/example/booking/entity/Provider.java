package com.example.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "providers")
@Getter @Setter
public class Provider {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private String title;
    private String bio;

    @ManyToMany
    @JoinTable(name = "provider_services",
            joinColumns = @JoinColumn(name = "provider_id"),
            inverseJoinColumns = @JoinColumn(name = "service_id"))
    private Set<ServiceOffering> services = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "working_hours", joinColumns = @JoinColumn(name = "provider_id"))
    private Set<TimeRange> workingHours = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "provider_breaks", joinColumns = @JoinColumn(name = "provider_id"))
    private Set<TimeRange> breaks = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "unavailable_dates", joinColumns = @JoinColumn(name = "provider_id"))
    @Column(name = "off_date")
    private Set<LocalDate> unavailableDates = new HashSet<>();
}
