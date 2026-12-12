package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="admin_activity", indexes={@Index(name="ix_admin_activity_created", columnList="created_at"),@Index(name="ix_admin_activity_actor", columnList="actor_id")})
public class AdminActivity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="actor_id") private AppUser actor;
    @Column(nullable=false,length=80) private String action;
    @Column(nullable=false,length=40) private String targetType;
    private Long targetId;
    @Column(length=1000) private String details;
    @Column(nullable=false,updatable=false) private Instant createdAt=Instant.now();
    protected AdminActivity() {}
    public AdminActivity(AppUser actor,String action,String targetType,Long targetId,String details){this.actor=actor;this.action=action;this.targetType=targetType;this.targetId=targetId;this.details=details;}
    public Long getId(){return id;} public AppUser getActor(){return actor;} public String getAction(){return action;}
    public String getTargetType(){return targetType;} public Long getTargetId(){return targetId;} public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
