package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name="events", indexes={@Index(name="ix_events_starts_at", columnList="starts_at"),@Index(name="ix_events_location", columnList="location"),@Index(name="ix_events_category", columnList="category_id"),@Index(name="ix_events_type_status", columnList="event_type,status")})
public class Event {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=140) private String title;
    @Column(nullable=false,length=4000) private String description;
    @Column(nullable=false,length=160) private String location;
    @Column(nullable=false) private Instant startsAt;
    @Column(nullable=false) private Instant endsAt;
    @Column(nullable=false) private Integer capacity;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="organizer_id") private AppUser organizer;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="category_id") private EventCategory category;
    @Enumerated(EnumType.STRING) @Column(name="event_type",nullable=false,length=20) private EventType eventType=EventType.IN_PERSON;
    @Column(name="poster_url",length=500) private String posterUrl;
    private Instant registrationDeadline;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private EventStatus status=EventStatus.PUBLISHED;
    @Version @Column(nullable=false) private Long version=0L;
    @OneToMany(mappedBy="event",cascade=CascadeType.ALL,orphanRemoval=true) private List<EventRegistration> registrations=new ArrayList<>();
    @OneToMany(mappedBy="event",cascade=CascadeType.ALL,orphanRemoval=true) private Set<EventBookmark> bookmarks=new HashSet<>();
    @OneToMany(mappedBy="event",cascade=CascadeType.ALL,orphanRemoval=true) private List<EventReview> reviews=new ArrayList<>();
    @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();

    protected Event() {}
    public Event(String title,String description,String location,Instant startsAt,Instant endsAt,Integer capacity,AppUser organizer){
        this.title=title;this.description=description;this.location=location;this.startsAt=startsAt;this.endsAt=endsAt;this.capacity=capacity;this.organizer=organizer;
    }
    public void update(String title,String description,String location,Instant startsAt,Instant endsAt,Integer capacity,
                       EventCategory category,EventType type,Instant registrationDeadline,EventStatus status){
        this.title=title;this.description=description;this.location=location;this.startsAt=startsAt;this.endsAt=endsAt;this.capacity=capacity;
        this.category=category;this.eventType=type;this.registrationDeadline=registrationDeadline;this.status=status;
    }
    public void setPosterUrl(String posterUrl){this.posterUrl=posterUrl;}
    public void addRegistration(EventRegistration registration){registrations.add(registration);}
    public void removeRegistration(EventRegistration registration){registrations.remove(registration);}
    public long activeRegistrationCount(){return registrations.stream().filter(r->r.getStatus()==RegistrationStatus.REGISTERED).count();}
    public Set<AppUser> getAttendees(){return registrations.stream().filter(r->r.getStatus()==RegistrationStatus.REGISTERED).map(EventRegistration::getUser).collect(Collectors.toSet());}
    public Long getId(){return id;} public String getTitle(){return title;} public String getDescription(){return description;}
    public String getLocation(){return location;} public Instant getStartsAt(){return startsAt;} public Instant getEndsAt(){return endsAt;}
    public Integer getCapacity(){return capacity;} public AppUser getOrganizer(){return organizer;} public EventCategory getCategory(){return category;}
    public EventType getEventType(){return eventType;} public String getPosterUrl(){return posterUrl;} public Instant getRegistrationDeadline(){return registrationDeadline;}
    public EventStatus getStatus(){return status;} public Long getVersion(){return version;} public List<EventRegistration> getRegistrations(){return registrations;}
    public Set<EventBookmark> getBookmarks(){return bookmarks;} public List<EventReview> getReviews(){return reviews;} public Instant getCreatedAt(){return createdAt;}
}
