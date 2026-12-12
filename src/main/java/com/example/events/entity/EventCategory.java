package com.example.events.entity;

import jakarta.persistence.*;

@Entity
@Table(name="event_categories", uniqueConstraints=@UniqueConstraint(name="uk_event_categories_slug", columnNames="slug"))
public class EventCategory {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=80) private String name;
    @Column(nullable=false, length=90) private String slug;
    @Column(length=500) private String description;

    protected EventCategory() {}
    public EventCategory(String name, String slug, String description) { this.name=name; this.slug=slug; this.description=description; }
    public Long getId(){return id;} public String getName(){return name;} public String getSlug(){return slug;} public String getDescription(){return description;}
}
