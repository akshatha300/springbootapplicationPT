package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="notifications", indexes=@Index(name="ix_notifications_user_created", columnList="user_id,created_at"))
public class Notification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private AppUser user;
    @Column(nullable=false, length=40) private String type;
    @Column(nullable=false, length=500) private String message;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="event_id") private Event event;
    private Instant readAt;
    @Column(nullable=false, updatable=false) private Instant createdAt=Instant.now();
    protected Notification() {}
    public Notification(AppUser user,String type,String message,Event event){this.user=user;this.type=type;this.message=message;this.event=event;}
    public void markRead(){if(readAt==null)readAt=Instant.now();}
    public Long getId(){return id;} public AppUser getUser(){return user;} public String getType(){return type;}
    public String getMessage(){return message;} public Event getEvent(){return event;} public Instant getReadAt(){return readAt;} public Instant getCreatedAt(){return createdAt;}
}
