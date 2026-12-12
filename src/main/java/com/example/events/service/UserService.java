package com.example.events.service;

import com.example.events.dto.EventDtos.*;
import com.example.events.entity.*;
import com.example.events.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Comparator;

@Service @Transactional
public class UserService {
    private final UserRepository users;private final UserProfileRepository profiles;private final EventRegistrationRepository registrations;
    private final EventBookmarkRepository bookmarks;private final NotificationRepository notifications;private final EventService events;private final UploadStorageService storage;
    public UserService(UserRepository users,UserProfileRepository profiles,EventRegistrationRepository registrations,EventBookmarkRepository bookmarks,NotificationRepository notifications,EventService events,UploadStorageService storage){this.users=users;this.profiles=profiles;this.registrations=registrations;this.bookmarks=bookmarks;this.notifications=notifications;this.events=events;this.storage=storage;}
    @Transactional(readOnly=true)
    public ProfileResponse me(String email){AppUser u=user(email);UserProfile p=profiles.findById(u.getId()).orElse(null);return profileDto(u,p);}
    public ProfileResponse update(String email,ProfileRequest request){AppUser u=user(email);if(request.name()!=null&&!request.name().isBlank())u.setName(request.name().trim());UserProfile p=profiles.findById(u.getId()).orElseGet(()->new UserProfile(u));p.update(request.bio(),request.location());profiles.save(p);return profileDto(u,p);}
    public ProfileResponse avatar(String email,MultipartFile file){AppUser u=user(email);UserProfile p=profiles.findById(u.getId()).orElseGet(()->new UserProfile(u));p.avatar(storage.store(file,"avatars"));profiles.save(p);return profileDto(u,p);}
    @Transactional(readOnly=true)
    public DashboardResponse dashboard(String email){AppUser u=user(email);Instant now=Instant.now();var next=registrations.findByUserIdAndStatusOrderByRegisteredAtDesc(u.getId(),RegistrationStatus.REGISTERED).stream().filter(r->r.getEvent().getStartsAt().isAfter(now)).map(r->new RegistrationResponse(r.getId(),r.getEvent().getId(),r.getEvent().getTitle(),u.getId(),u.getName(),u.getEmail(),r.getEvent().getStartsAt(),r.getEvent().getLocation(),r.getEvent().getPosterUrl(),r.getStatus().name(),r.getRegisteredAt(),r.getCancelledAt())).sorted(Comparator.comparing(RegistrationResponse::startsAt)).limit(5).toList();
        return new DashboardResponse(registrations.countByStatusAndUserId(RegistrationStatus.REGISTERED,u.getId()),registrations.countByUserIdAndStatusAndEventStartsAtAfter(u.getId(),RegistrationStatus.REGISTERED,now),registrations.countByUserIdAndStatusAndEventEndsAtBefore(u.getId(),RegistrationStatus.REGISTERED,now),bookmarks.findByUserIdOrderByCreatedAtDesc(u.getId()).size(),notifications.countByUserIdAndReadAtIsNull(u.getId()),next);
    }
    @Transactional(readOnly=true)
    public java.util.List<NotificationResponse> notifications(String email){AppUser u=user(email);return notifications.findTop50ByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(n->new NotificationResponse(n.getId(),n.getType(),n.getMessage(),n.getEvent()==null?null:n.getEvent().getId(),n.getReadAt(),n.getCreatedAt())).toList();}
    public void markNotificationRead(String email,Long id){AppUser u=user(email);Notification n=notifications.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Notification not found"));if(!n.getUser().getId().equals(u.getId()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This notification belongs to another account");n.markRead();}
    private ProfileResponse profileDto(AppUser u,UserProfile p){return new ProfileResponse(u.getId(),u.getName(),u.getEmail(),u.getRole().name(),p==null?null:p.getBio(),p==null?null:p.getLocation(),p==null?null:p.getAvatarUrl(),u.getCreatedAt());}
    private AppUser user(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));}
}
