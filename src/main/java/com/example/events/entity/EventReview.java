package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="event_reviews", uniqueConstraints=@UniqueConstraint(name="uk_review_event_user", columnNames={"event_id","user_id"}), indexes=@Index(name="ix_reviews_event_created", columnList="event_id,created_at"))
public class EventReview {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="event_id", nullable=false) private Event event;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private AppUser user;
    @Column(nullable=false) private int rating;
    @Column(length=2000) private String comment;
    @Column(nullable=false, updatable=false) private Instant createdAt=Instant.now();
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    protected EventReview() {}
    public EventReview(Event event, AppUser user, int rating, String comment){this.event=event;this.user=user;this.rating=rating;this.comment=comment;}
    public void update(int rating,String comment){this.rating=rating;this.comment=comment;this.updatedAt=Instant.now();}
    public Long getId(){return id;} public Event getEvent(){return event;} public AppUser getUser(){return user;}
    public int getRating(){return rating;} public String getComment(){return comment;} public Instant getCreatedAt(){return createdAt;}
}
