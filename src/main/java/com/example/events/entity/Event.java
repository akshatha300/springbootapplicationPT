package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity @Table(name = "events")
public class Event {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=140) private String title;
    @Column(nullable=false, length=4000) private String description;
    @Column(nullable=false, length=160) private String location;
    @Column(nullable=false) private Instant startsAt;
    @Column(nullable=false) private Instant endsAt;
    @Column(nullable=false) private Integer capacity;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="organizer_id") private AppUser organizer;
    @ManyToMany
    @JoinTable(name="event_attendees", joinColumns=@JoinColumn(name="event_id"), inverseJoinColumns=@JoinColumn(name="user_id"))
    private Set<AppUser> attendees = new HashSet<>();
    @Column(nullable=false, updatable=false) private Instant createdAt=Instant.now();
    protected Event() {}
    public Event(String title,String description,String location,Instant startsAt,Instant endsAt,Integer capacity,AppUser organizer){
        this.title=title;this.description=description;this.location=location;this.startsAt=startsAt;this.endsAt=endsAt;this.capacity=capacity;this.organizer=organizer;
    }
    public Long getId(){return id;} public String getTitle(){return title;} public String getDescription(){return description;}
    public String getLocation(){return location;} public Instant getStartsAt(){return startsAt;} public Instant getEndsAt(){return endsAt;}
    public Integer getCapacity(){return capacity;} public AppUser getOrganizer(){return organizer;} public Set<AppUser> getAttendees(){return attendees;}
    public Instant getCreatedAt(){return createdAt;}
    public void update(String title,String description,String location,Instant startsAt,Instant endsAt,Integer capacity){
        this.title=title;this.description=description;this.location=location;this.startsAt=startsAt;this.endsAt=endsAt;this.capacity=capacity;
    }
}
