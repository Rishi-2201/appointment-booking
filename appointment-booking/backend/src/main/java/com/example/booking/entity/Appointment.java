package com.example.booking.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "appointments")
@Getter @Setter
public class Appointment {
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

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20)")
    private Status status = Status.PENDING;

    private BigDecimal price;
    private String notes;
    private boolean reminderSent;
    private Instant createdAt = Instant.now();
}
