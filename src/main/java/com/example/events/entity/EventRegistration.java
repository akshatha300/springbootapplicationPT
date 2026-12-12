package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="event_registrations", uniqueConstraints=@UniqueConstraint(name="uk_registration_event_user", columnNames={"event_id","user_id"}), indexes={
    @Index(name="ix_registration_user_status", columnList="user_id,status"), @Index(name="ix_registration_event_status", columnList="event_id,status")})
public class EventRegistration {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="event_id", nullable=false) private Event event;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private AppUser user;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private RegistrationStatus status=RegistrationStatus.REGISTERED;
    @Column(nullable=false, updatable=false) private Instant registeredAt=Instant.now();
    private Instant cancelledAt;

    protected EventRegistration() {}
    public EventRegistration(Event event, AppUser user) { this.event=event; this.user=user; }
    public void cancel(){status=RegistrationStatus.CANCELLED; cancelledAt=Instant.now();}
    public void reactivate(){status=RegistrationStatus.REGISTERED; cancelledAt=null;}
    public Long getId(){return id;} public Event getEvent(){return event;} public AppUser getUser(){return user;}
    public RegistrationStatus getStatus(){return status;} public Instant getRegisteredAt(){return registeredAt;} public Instant getCancelledAt(){return cancelledAt;}
}
