package com.example.events.service;

import com.example.events.dto.EventDtos.*;
import com.example.events.entity.*;
import com.example.events.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@Service @Transactional
public class EventService {
    private final EventRepository events;private final UserRepository users;
    public EventService(EventRepository events,UserRepository users){this.events=events;this.users=users;}
    @Transactional(readOnly=true) public List<EventResponse> all(String email){Long userId=users.findByEmailIgnoreCase(email).map(AppUser::getId).orElse(null);return events.findAllByOrderByStartsAtAsc().stream().map(e->dto(e,userId)).toList();}
    @Transactional(readOnly=true) public EventResponse get(Long id,String email){return dto(find(id),userId(email));}
    @Transactional(readOnly=true) public List<EventResponse> mine(String email){Long id=userId(email);return events.findDistinctByAttendees_IdOrderByStartsAtAsc(id).stream().map(e->dto(e,id)).toList();}
    public EventResponse create(EventRequest r,String email){validate(r);AppUser organizer=user(email);Event e=events.save(new Event(r.title().trim(),r.description().trim(),r.location().trim(),r.startsAt(),r.endsAt(),r.capacity(),organizer));return dto(e,organizer.getId());}
    public EventResponse update(Long id,EventRequest r,String email,boolean admin){validate(r);Event e=find(id);authorizeOrganizer(e,email,admin);if(e.getAttendees().size()>r.capacity())throw new ResponseStatusException(HttpStatus.CONFLICT,"Capacity is below the current attendee count");e.update(r.title().trim(),r.description().trim(),r.location().trim(),r.startsAt(),r.endsAt(),r.capacity());return dto(e,userId(email));}
    public void delete(Long id,String email,boolean admin){Event e=find(id);authorizeOrganizer(e,email,admin);events.delete(e);}
    public EventResponse join(Long id,String email){Event e=find(id);AppUser u=user(email);if(e.getAttendees().contains(u))throw new ResponseStatusException(HttpStatus.CONFLICT,"You have already joined this event");if(e.getAttendees().size()>=e.getCapacity())throw new ResponseStatusException(HttpStatus.CONFLICT,"This event is full");if(e.getEndsAt().isBefore(Instant.now()))throw new ResponseStatusException(HttpStatus.CONFLICT,"This event has ended");e.getAttendees().add(u);return dto(e,u.getId());}
    public EventResponse leave(Long id,String email){Event e=find(id);AppUser u=user(email);if(!e.getAttendees().remove(u))throw new ResponseStatusException(HttpStatus.CONFLICT,"You have not joined this event");return dto(e,u.getId());}
    private void validate(EventRequest r){if(!r.endsAt().isAfter(r.startsAt()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"End time must be after start time");}
    private void authorizeOrganizer(Event e,String email,boolean admin){if(!admin&&!e.getOrganizer().getEmail().equalsIgnoreCase(email))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You can only manage your own events");}
    private Event find(Long id){return events.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));}
    private AppUser user(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));}
    private Long userId(String email){return email==null?null:users.findByEmailIgnoreCase(email).map(AppUser::getId).orElse(null);}
    private EventResponse dto(Event e,Long userId){return new EventResponse(e.getId(),e.getTitle(),e.getDescription(),e.getLocation(),e.getStartsAt(),e.getEndsAt(),e.getCapacity(),e.getAttendees().size(),userId!=null&&e.getAttendees().stream().anyMatch(u->u.getId().equals(userId)),e.getOrganizer().getId(),e.getOrganizer().getName(),e.getAttendees().stream().map(AppUser::getName).toList());}
}
