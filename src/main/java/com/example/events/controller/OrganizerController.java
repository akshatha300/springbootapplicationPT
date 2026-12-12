package com.example.events.controller;

import com.example.events.dto.EventDtos.*;
import com.example.events.entity.*;
import com.example.events.repository.*;
import com.example.events.service.EventService;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.List;

@RestController @RequestMapping("/api/organizer")
public class OrganizerController {
    private final EventRepository events;private final EventRegistrationRepository registrations;private final EventService service;private final UserRepository users;
    public OrganizerController(EventRepository events,EventRegistrationRepository registrations,EventService service,UserRepository users){this.events=events;this.registrations=registrations;this.service=service;this.users=users;}
    @GetMapping("/dashboard") public OrganizerStatsResponse dashboard(Authentication a){AppUser u=users.findByEmailIgnoreCase(a.getName()).orElseThrow();Instant now=Instant.now();return new OrganizerStatsResponse(events.countByOrganizerId(u.getId()),events.countByOrganizerIdAndStatus(u.getId(),EventStatus.PUBLISHED),registrations.countByEventOrganizerIdAndStatus(u.getId(),RegistrationStatus.REGISTERED),registrations.countByEventOrganizerIdAndStatusAndEventStartsAtAfter(u.getId(),RegistrationStatus.REGISTERED,now));}
    @GetMapping("/events") public List<EventResponse> events(Authentication a){return service.managedBy(a.getName());}
    @GetMapping("/events/{id}/registrations") public List<RegistrationResponse> participants(@PathVariable Long id,Authentication a){return service.registrationsForEvent(id,a.getName(),isAdmin(a));}
    @DeleteMapping("/events/{id}/registrations/{registrationId}") public void cancelParticipant(@PathVariable Long id,@PathVariable Long registrationId,Authentication a){service.cancelParticipant(id,registrationId,a.getName(),isAdmin(a));}
    @PostMapping("/events/{id}/poster") public PosterResponse poster(@PathVariable Long id,@RequestParam("file") MultipartFile file,Authentication a){return service.uploadPoster(id,a.getName(),isAdmin(a),file);}
    private boolean isAdmin(Authentication a){return a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ADMIN"));}
}
