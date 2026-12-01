package com.example.events.service;

import com.example.events.dto.AuthDtos.*;
import com.example.events.entity.AppUser;
import com.example.events.repository.UserRepository;
import com.example.events.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service public class AuthService {
    private final UserRepository users;private final PasswordEncoder encoder;private final AuthenticationManager auth;private final JwtService jwt;
    public AuthService(UserRepository users,PasswordEncoder encoder,AuthenticationManager auth,JwtService jwt){this.users=users;this.encoder=encoder;this.auth=auth;this.jwt=jwt;}
    @Transactional public AuthResponse register(RegisterRequest req){
        String email=req.email().trim().toLowerCase();if(users.existsByEmailIgnoreCase(email))throw new ResponseStatusException(HttpStatus.CONFLICT,"Email is already registered");
        AppUser saved=users.save(new AppUser(email,encoder.encode(req.password()),req.name().trim()));return response(saved);
    }
    public AuthResponse login(LoginRequest req){auth.authenticate(new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(),req.password()));return response(users.findByEmailIgnoreCase(req.email().trim()).orElseThrow());}
    private AuthResponse response(AppUser u){var principal=User.withUsername(u.getEmail()).password(u.getPassword()).roles(u.getRole().name()).build();return new AuthResponse(jwt.generate(principal),"Bearer",jwt.expirationMs()/1000,new UserResponse(u.getId(),u.getName(),u.getEmail(),u.getRole().name()));}
}
