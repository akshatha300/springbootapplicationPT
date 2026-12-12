package com.example.events.controller;

import com.example.events.dto.EventDtos.*;
import com.example.events.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;
    public AdminController(AdminService service){this.service=service;}
    @GetMapping("/stats") public AdminStatsResponse stats(){return service.stats();}
    @GetMapping("/users") public PageResponse<UserAdminResponse> users(@RequestParam(required=false) String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.users(q,page,size);}
    @PutMapping("/users/{id}/role") public UserAdminResponse role(@PathVariable Long id,@Valid @RequestBody RoleUpdateRequest request,Authentication a){return service.role(id,request.role(),a.getName());}
    @PatchMapping("/users/{id}/enabled") public UserAdminResponse enabled(@PathVariable Long id,@RequestBody EnabledRequest request,Authentication a){return service.enabled(id,request.enabled(),a.getName());}
    @GetMapping("/events") public PageResponse<EventResponse> events(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,Authentication a){return service.events(page,size,a.getName());}
    @DeleteMapping("/events/{id}") public void deleteEvent(@PathVariable Long id,Authentication a){service.deleteEvent(id,a.getName());}
    @GetMapping("/registrations") public PageResponse<AdminRegistrationResponse> registrations(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.registrations(page,size);}
    @DeleteMapping("/registrations/{id}") public void cancelRegistration(@PathVariable Long id,Authentication a){service.cancelRegistration(id,a.getName());}
    @GetMapping("/activity") public PageResponse<ActivityResponse> activity(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return service.activity(page,size);}
}
