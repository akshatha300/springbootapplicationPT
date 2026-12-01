package com.example.events.controller;
import com.example.events.dto.EventDtos.*;
import com.example.events.service.EventService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/events")
public class EventController {
 private final EventService service;public EventController(EventService service){this.service=service;}
 @GetMapping public List<EventResponse> all(Authentication a){return service.all(a==null?null:a.getName());}
 @GetMapping("/{id}") public EventResponse get(@PathVariable Long id,Authentication a){return service.get(id,a==null?null:a.getName());}
 @PostMapping public EventResponse create(@Valid @RequestBody EventRequest r,Authentication a){return service.create(r,a.getName());}
 @PutMapping("/{id}") public EventResponse update(@PathVariable Long id,@Valid @RequestBody EventRequest r,Authentication a){return service.update(id,r,a.getName(),admin(a));}
 @DeleteMapping("/{id}") public void delete(@PathVariable Long id,Authentication a){service.delete(id,a.getName(),admin(a));}
 @PostMapping("/{id}/attendees") public EventResponse join(@PathVariable Long id,Authentication a){return service.join(id,a.getName());}
 @DeleteMapping("/{id}/attendees") public EventResponse leave(@PathVariable Long id,Authentication a){return service.leave(id,a.getName());}
 @GetMapping("/mine") public List<EventResponse> mine(Authentication a){return service.mine(a.getName());}
 private boolean admin(Authentication a){return a.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals);}
}
