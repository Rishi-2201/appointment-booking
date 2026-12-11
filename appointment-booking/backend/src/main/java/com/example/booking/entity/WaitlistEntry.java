package com.example.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "waitlist")
@Getter @Setter
public class WaitlistEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false) @JoinColumn(name = "customer_id")
    private User customer;

    @ManyToOne(optional = false) @JoinColumn(name = "provider_id")
    private Provider provider;

    @ManyToOne(optional = false) @JoinColumn(name = "service_id")
    private ServiceOffering service;

    private Instant startAt;
    private Instant endAt;
    /** true once the slot has opened up again */
    private boolean notified;
}
