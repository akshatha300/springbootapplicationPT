package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="event_bookmarks", uniqueConstraints=@UniqueConstraint(name="uk_bookmark_event_user", columnNames={"event_id","user_id"}), indexes=@Index(name="ix_bookmark_user_created", columnList="user_id,created_at"))
public class EventBookmark {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="event_id", nullable=false) private Event event;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private AppUser user;
    @Column(nullable=false, updatable=false) private Instant createdAt=Instant.now();
    protected EventBookmark() {}
    public EventBookmark(Event event, AppUser user){this.event=event;this.user=user;}
    public Long getId(){return id;} public Event getEvent(){return event;} public AppUser getUser(){return user;} public Instant getCreatedAt(){return createdAt;}
}
