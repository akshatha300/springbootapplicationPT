package com.example.events.service;

import com.example.events.dto.EventDtos.*;
import com.example.events.entity.*;
import com.example.events.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service @Transactional
public class AdminService {
    private final UserRepository users;private final EventRepository events;private final EventRegistrationRepository registrations;
    private final EventReviewRepository reviews;private final AdminActivityRepository activity;private final EventService eventService;
    public AdminService(UserRepository users,EventRepository events,EventRegistrationRepository registrations,EventReviewRepository reviews,AdminActivityRepository activity,EventService eventService){this.users=users;this.events=events;this.registrations=registrations;this.reviews=reviews;this.activity=activity;this.eventService=eventService;}
    @Transactional(readOnly=true)
    public AdminStatsResponse stats(){return new AdminStatsResponse(users.count(),users.countByRole(Role.ORGANIZER),events.count(),registrations.count(),reviews.count());}
    @Transactional(readOnly=true)
    public PageResponse<UserAdminResponse> users(String query,int page,int size){int p=Math.max(0,page),s=Math.max(1,Math.min(size,100));Page<AppUser> result=query==null||query.isBlank()?users.findAll(PageRequest.of(p,s)):users.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(query.trim(),query.trim(),PageRequest.of(p,s));return new PageResponse<>(result.getContent().stream().map(this::userDto).toList(),p,s,result.getTotalElements(),result.getTotalPages());}
    public UserAdminResponse role(Long userId,Role role,String adminEmail){AppUser actor=actor(adminEmail),target=target(userId);if(target.getRole()==Role.ADMIN&&role!=Role.ADMIN&&users.countByRole(Role.ADMIN)<=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"The platform must keep at least one administrator");Role old=target.getRole();target.setRole(role);activity.save(new AdminActivity(actor,"ROLE_CHANGED","USER",userId,old+" → "+role));return userDto(target);}
    public UserAdminResponse enabled(Long userId,boolean enabled,String adminEmail){AppUser actor=actor(adminEmail),target=target(userId);if(target.getId().equals(actor.getId())&&!enabled)throw new ResponseStatusException(HttpStatus.CONFLICT,"You cannot disable your own account");if(target.getRole()==Role.ADMIN&&!enabled&&users.countByRole(Role.ADMIN)<=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"The platform must keep at least one administrator");target.setEnabled(enabled);activity.save(new AdminActivity(actor,enabled?"USER_ENABLED":"USER_DISABLED","USER",userId,null));return userDto(target);}
    @Transactional(readOnly=true)
    public PageResponse<EventResponse> events(int page,int size,String adminEmail){return eventService.adminPage(page,size,adminEmail);}
    public void deleteEvent(Long eventId,String adminEmail){AppUser actor=actor(adminEmail);eventService.delete(eventId,adminEmail,true);activity.save(new AdminActivity(actor,"EVENT_DELETED","EVENT",eventId,null));}
    @Transactional(readOnly=true)
    public PageResponse<AdminRegistrationResponse> registrations(int page,int size){int p=Math.max(0,page),s=Math.max(1,Math.min(size,100));Page<EventRegistration> result=registrations.findAllByOrderByRegisteredAtDesc(PageRequest.of(p,s));List<AdminRegistrationResponse> items=result.getContent().stream().map(r->new AdminRegistrationResponse(r.getId(),r.getEvent().getId(),r.getEvent().getTitle(),r.getUser().getId(),r.getUser().getName(),r.getUser().getEmail(),r.getStatus().name(),r.getRegisteredAt(),r.getCancelledAt())).toList();return new PageResponse<>(items,p,s,result.getTotalElements(),result.getTotalPages());}
    public void cancelRegistration(Long registrationId,String adminEmail){AppUser actor=actor(adminEmail);EventRegistration r=registrations.findById(registrationId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Registration not found"));eventService.cancelParticipant(r.getEvent().getId(),registrationId,adminEmail,true);activity.save(new AdminActivity(actor,"REGISTRATION_CANCELLED","REGISTRATION",registrationId,null));}
    @Transactional(readOnly=true)
    public PageResponse<ActivityResponse> activity(int page,int size){int p=Math.max(0,page),s=Math.max(1,Math.min(size,100));Page<AdminActivity> result=activity.findAllByOrderByCreatedAtDesc(PageRequest.of(p,s));List<ActivityResponse> items=result.getContent().stream().map(a->new ActivityResponse(a.getId(),a.getActor()==null?null:a.getActor().getId(),a.getActor()==null?"System":a.getActor().getName(),a.getAction(),a.getTargetType(),a.getTargetId(),a.getDetails(),a.getCreatedAt())).toList();return new PageResponse<>(items,p,s,result.getTotalElements(),result.getTotalPages());}
    private AppUser actor(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));}
    private AppUser target(Long id){return users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));}
    private UserAdminResponse userDto(AppUser u){return new UserAdminResponse(u.getId(),u.getName(),u.getEmail(),u.getRole().name(),u.isEnabled(),u.getCreatedAt());}
}
