package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="user_profiles")
public class UserProfile {
    @Id private Long userId;
    @MapsId @OneToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id") private AppUser user;
    @Column(length=1000) private String bio;
    @Column(length=160) private String location;
    @Column(length=500) private String avatarUrl;
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    protected UserProfile() {}
    public UserProfile(AppUser user){this.user=user;}
    public void update(String bio,String location){this.bio=bio;this.location=location;this.updatedAt=Instant.now();}
    public void avatar(String url){this.avatarUrl=url;this.updatedAt=Instant.now();}
    public Long getUserId(){return userId;} public AppUser getUser(){return user;} public String getBio(){return bio;}
    public String getLocation(){return location;} public String getAvatarUrl(){return avatarUrl;} public Instant getUpdatedAt(){return updatedAt;}
}
