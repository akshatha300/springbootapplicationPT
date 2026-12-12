package com.example.events.service;

import com.example.events.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository users;
    public UserDetailsServiceImpl(UserRepository users){this.users=users;}
    @Override public UserDetails loadUserByUsername(String email){
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->new UsernameNotFoundException("User not found"));
        return User.withUsername(user.getEmail()).password(user.getPassword()).disabled(!user.isEnabled()).authorities(new SimpleGrantedAuthority("ROLE_"+user.getRole().name())).build();
    }
}
