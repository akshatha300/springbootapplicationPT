package com.example.events.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name = "users")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 190) private String email;
    @Column(nullable = false) private String password;
    @Column(nullable = false, length = 100) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Role role = Role.USER;
    @Column(nullable=false) private boolean enabled=true;
    @Column(nullable = false, updatable = false) private Instant createdAt = Instant.now();
    protected AppUser() {}
    public AppUser(String email, String password, String name) { this(email,password,name,Role.USER); }
    public AppUser(String email, String password, String name, Role role) { this.email=email; this.password=password; this.name=name; this.role=role; }
    public Long getId(){return id;} public String getEmail(){return email;} public String getPassword(){return password;}
    public String getName(){return name;} public Role getRole(){return role;} public Instant getCreatedAt(){return createdAt;}
    public boolean isEnabled(){return enabled;} public void setRole(Role role){this.role=role;} public void setEnabled(boolean enabled){this.enabled=enabled;}
    public void setName(String name){this.name=name;}
}
