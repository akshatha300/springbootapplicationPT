package com.example.events.controller;

import com.example.events.dto.EventDtos.*;
import com.example.events.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController @RequestMapping("/api/users/me")
public class UserController {
    private final UserService service;
    public UserController(UserService service){this.service=service;}
    @GetMapping public ProfileResponse me(Authentication auth){return service.me(auth.getName());}
    @GetMapping("/dashboard") public DashboardResponse dashboard(Authentication auth){return service.dashboard(auth.getName());}
    @GetMapping("/profile") public ProfileResponse profile(Authentication auth){return service.me(auth.getName());}
    @PutMapping("/profile") public ProfileResponse updateProfile(@Valid @RequestBody ProfileRequest request,Authentication auth){return service.update(auth.getName(),request);}
    @PostMapping("/avatar") public ProfileResponse avatar(@RequestParam("file") MultipartFile file,Authentication auth){return service.avatar(auth.getName(),file);}
    @GetMapping("/notifications") public List<NotificationResponse> notifications(Authentication auth){return service.notifications(auth.getName());}
    @PostMapping("/notifications/{id}/read") public void markRead(@PathVariable Long id,Authentication auth){service.markNotificationRead(auth.getName(),id);}
}
