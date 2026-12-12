package com.example.events.controller;

import com.example.events.dto.EventDtos.*;
import com.example.events.entity.EventType;
import com.example.events.service.EventService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.List;

@RestController @RequestMapping("/api/events")
public class EventController {
    private final EventService service;
    public EventController(EventService service){this.service=service;}

    @GetMapping public PageResponse<EventResponse> search(@RequestParam(required=false) String q,@RequestParam(required=false) String location,
        @RequestParam(required=false) Long categoryId,@RequestParam(required=false) EventType type,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue="DATE_ASC") String sort,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="12") int size,Authentication a){
        Instant start=from==null?null:from.atStartOfDay(ZoneOffset.UTC).toInstant();Instant end=to==null?null:to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return service.search(a==null?null:a.getName(),q,location,categoryId,type,start,end,sort,page,size);
    }
    @GetMapping("/featured") public PageResponse<EventResponse> featured(@RequestParam(defaultValue="8") int size,Authentication a){return service.featured(a==null?null:a.getName(),size);}
    @GetMapping("/recommended") public PageResponse<EventResponse> recommended(@RequestParam(defaultValue="8") int size,Authentication a){return service.recommended(a==null?null:a.getName(),size);}
    @GetMapping("/categories") public List<CategoryResponse> categories(){return service.categories();}
    @GetMapping("/mine") public List<EventResponse> mine(Authentication a){return service.joinedEvents(a.getName());}
    @GetMapping("/mine/registrations") public List<RegistrationResponse> registrations(Authentication a){return service.registrationsForUser(a.getName());}
    @GetMapping("/mine/bookmarks") public List<EventResponse> bookmarks(Authentication a){return service.savedEvents(a.getName());}
    @GetMapping("/{id}") public EventResponse get(@PathVariable Long id,Authentication a){return service.get(id,a==null?null:a.getName());}
    @PostMapping public EventResponse create(@Valid @RequestBody EventRequest r,Authentication a){return service.create(r,a.getName());}
    @PutMapping("/{id}") public EventResponse update(@PathVariable Long id,@Valid @RequestBody EventRequest r,Authentication a){return service.update(id,r,a.getName(),admin(a));}
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id,Authentication a){service.delete(id,a.getName(),admin(a));}
    @PostMapping("/{id}/registrations") public EventResponse register(@PathVariable Long id,Authentication a){return service.register(id,a.getName());}
    @DeleteMapping("/{id}/registrations") public EventResponse cancel(@PathVariable Long id,Authentication a){return service.cancelRegistration(id,a.getName());}
    @PostMapping("/{id}/attendees") public EventResponse legacyJoin(@PathVariable Long id,Authentication a){return service.register(id,a.getName());}
    @DeleteMapping("/{id}/attendees") public EventResponse legacyLeave(@PathVariable Long id,Authentication a){return service.cancelRegistration(id,a.getName());}
    @PostMapping("/{id}/bookmarks") public EventResponse bookmark(@PathVariable Long id,Authentication a){return service.bookmark(id,a.getName());}
    @DeleteMapping("/{id}/bookmarks") public void unbookmark(@PathVariable Long id,Authentication a){service.unbookmark(id,a.getName());}
    @GetMapping("/{id}/registrations") public List<RegistrationResponse> eventRegistrations(@PathVariable Long id,Authentication a){return service.registrationsForEvent(id,a.getName(),admin(a));}
    @GetMapping("/{id}/reviews") public List<ReviewResponse> reviews(@PathVariable Long id){return service.eventReviews(id);}
    @GetMapping("/{id}/rating") public RatingSummary rating(@PathVariable Long id){return service.ratingSummary(id);}
    @PostMapping("/{id}/reviews") public ReviewResponse review(@PathVariable Long id,@Valid @RequestBody ReviewRequest r,Authentication a){return service.review(id,a.getName(),r);}
    private boolean admin(Authentication a){return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals);}
}
