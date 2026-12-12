package com.example.events.service;

import com.example.events.dto.EventDtos.*;
import com.example.events.entity.*;
import com.example.events.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.*;

@Service @Transactional
public class EventService {
    private final EventRepository events; private final UserRepository users; private final EventCategoryRepository categories;
    private final EventRegistrationRepository registrations; private final EventBookmarkRepository bookmarks;
    private final EventReviewRepository reviews; private final NotificationRepository notifications; private final UploadStorageService storage;private final EmailNotificationService email;
    public EventService(EventRepository events,UserRepository users,EventCategoryRepository categories,
            EventRegistrationRepository registrations,EventBookmarkRepository bookmarks,EventReviewRepository reviews,NotificationRepository notifications,UploadStorageService storage,EmailNotificationService email){
        this.events=events;this.users=users;this.categories=categories;this.registrations=registrations;this.bookmarks=bookmarks;this.reviews=reviews;this.notifications=notifications;this.storage=storage;this.email=email;
    }

    @Transactional(readOnly=true)
    public PageResponse<EventResponse> search(String email,String term,String location,Long categoryId,EventType type,Instant from,Instant to,String sort,int page,int size){
        int safeSize=Math.max(1,Math.min(size,48)); int safePage=Math.max(page,0); Instant now=Instant.now();
        String q=clean(term),place=clean(location);
        Page<Event> result;
        if("POPULAR".equalsIgnoreCase(sort)||"TRENDING".equalsIgnoreCase(sort)){
            result=events.searchPopular(RegistrationStatus.REGISTERED,EventStatus.PUBLISHED,now,q,place,categoryId,type,from,to,PageRequest.of(safePage,safeSize));
        } else {
            Specification<Event> spec=(root,query,cb)->{
                var predicates=new ArrayList<jakarta.persistence.criteria.Predicate>();
                predicates.add(cb.equal(root.get("status"),EventStatus.PUBLISHED));
                predicates.add(cb.greaterThanOrEqualTo(root.get("endsAt"),now));
                if(q!=null){String pattern="%"+q.toLowerCase(Locale.ROOT)+"%";predicates.add(cb.or(cb.like(cb.lower(root.get("title")),pattern),cb.like(cb.lower(root.get("description")),pattern)));}
                if(place!=null)predicates.add(cb.like(cb.lower(root.get("location")),"%"+place.toLowerCase(Locale.ROOT)+"%"));
                if(categoryId!=null)predicates.add(cb.equal(root.get("category").get("id"),categoryId));
                if(type!=null)predicates.add(cb.equal(root.get("eventType"),type));
                if(from!=null)predicates.add(cb.greaterThanOrEqualTo(root.get("startsAt"),from));
                if(to!=null)predicates.add(cb.lessThan(root.get("startsAt"),to));
                return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
            };
            Sort order="DATE_DESC".equalsIgnoreCase(sort)?Sort.by(Sort.Direction.DESC,"startsAt"):Sort.by(Sort.Direction.ASC,"startsAt");
            result=events.findAll(spec,PageRequest.of(safePage,safeSize,order));
        }
        return pageResponse(result,email);
    }
    @Transactional(readOnly=true)
    public PageResponse<EventResponse> featured(String email,int size){return search(email,null,null,null,null,Instant.now(),null,"POPULAR",0,size);}
    @Transactional(readOnly=true)
    public PageResponse<EventResponse> recommended(String email,int size){
        if(email==null)return featured(null,size);AppUser u=user(email);Map<Long,Long> preference=new HashMap<>();
        registrations.findByUserIdAndStatusOrderByRegisteredAtDesc(u.getId(),RegistrationStatus.REGISTERED).stream().map(r->r.getEvent().getCategory()).filter(Objects::nonNull).forEach(c->preference.merge(c.getId(),1L,Long::sum));
        bookmarks.findByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(b->b.getEvent().getCategory()).filter(Objects::nonNull).forEach(c->preference.merge(c.getId(),1L,Long::sum));
        Long category=preference.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        return search(email,null,null,category,null,Instant.now(),null,"POPULAR",0,size);
    }
    @Transactional(readOnly=true)
    public EventResponse get(Long id,String email){return map(find(id),userId(email),counts(List.of(id)),bookmarkIds(email));}
    @Transactional(readOnly=true)
    public List<CategoryResponse> categories(){return categories.findAll(Sort.by("name")).stream().map(c->new CategoryResponse(c.getId(),c.getName(),c.getSlug(),c.getDescription())).toList();}
    @Transactional(readOnly=true)
    public List<EventResponse> managedBy(String email){AppUser owner=user(email);List<Event> list=events.findByOrganizerIdOrderByStartsAtAsc(owner.getId());Map<Long,Long> counts=counts(list.stream().map(Event::getId).toList());Set<Long> saved=bookmarkIds(email);return list.stream().map(e->map(e,owner.getId(),counts,saved)).toList();}
    @Transactional(readOnly=true)
    public List<EventResponse> joinedEvents(String email){AppUser u=user(email);List<Event> list=registrations.findByUserIdAndStatusOrderByRegisteredAtDesc(u.getId(),RegistrationStatus.REGISTERED).stream().map(r->r.getEvent()).toList();Map<Long,Long> counts=counts(list.stream().map(Event::getId).toList());Set<Long> saved=bookmarkIds(email);return list.stream().map(e->map(e,u.getId(),counts,saved)).toList();}
    @Transactional(readOnly=true)
    public PageResponse<EventResponse> adminPage(int page,int size,String email){Page<Event> result=events.findAll(PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)),Sort.by(Sort.Direction.DESC,"createdAt")));return pageResponse(result,email);}

    public EventResponse create(EventRequest r,String email){validate(r);AppUser organizer=user(email);Event e=new Event(r.title().trim(),r.description().trim(),r.location().trim(),r.startsAt(),r.endsAt(),r.capacity(),organizer);apply(e,r,null);return map(events.save(e),organizer.getId(),Map.of(),Set.of());}
    public EventResponse update(Long id,EventRequest r,String email,boolean admin){validate(r);Event e=events.findByIdForUpdate(id).orElseThrow(()->notFound("Event not found"));authorizeOrganizer(e,email,admin);if(registrations.countByEventIdAndStatus(id,RegistrationStatus.REGISTERED)>r.capacity())throw new ResponseStatusException(HttpStatus.CONFLICT,"Capacity is below the current registration count");apply(e,r,e.getStatus());return map(e,userId(email),counts(List.of(id)),bookmarkIds(email));}
    public void delete(Long id,String email,boolean admin){Event e=find(id);authorizeOrganizer(e,email,admin);events.deleteLegacyAttendeeLinks(id);storage.delete(e.getPosterUrl());events.delete(e);}
    public PosterResponse uploadPoster(Long id,String email,boolean admin,MultipartFile file){Event e=find(id);authorizeOrganizer(e,email,admin);String old=e.getPosterUrl();e.setPosterUrl(storage.store(file,"events"));storage.delete(old);return new PosterResponse(e.getPosterUrl());}
    public EventResponse register(Long eventId,String email){
        Event e=events.findByIdForUpdate(eventId).orElseThrow(()->notFound("Event not found"));AppUser u=user(email);
        if(e.getStatus()!=EventStatus.PUBLISHED)throw conflict("This event is not open for registration");
        Instant now=Instant.now();if(e.getEndsAt().isBefore(now))throw conflict("This event has ended");
        if(e.getRegistrationDeadline()!=null&&!e.getRegistrationDeadline().isAfter(now))throw conflict("Registration is closed");
        EventRegistration registration=registrations.findByEventIdAndUserId(eventId,u.getId()).orElse(null);
        if(registration!=null&&registration.getStatus()==RegistrationStatus.REGISTERED)throw conflict("You have already registered for this event");
        long count=registrations.countByEventIdAndStatus(eventId,RegistrationStatus.REGISTERED);
        if(count>=e.getCapacity())throw conflict("This event is full");
        if(registration==null)registrations.save(new EventRegistration(e,u));else registration.reactivate();
        notifications.save(new Notification(u,"REGISTRATION_CONFIRMED","You are registered for "+e.getTitle(),e));this.email.registrationConfirmed(u,e);
        return map(e,u.getId(),Map.of(eventId,count+1),bookmarkIds(email));
    }
    public EventResponse cancelRegistration(Long eventId,String email){
        AppUser u=user(email);EventRegistration r=registrations.findByEventIdAndUserId(eventId,u.getId()).orElseThrow(()->conflict("You are not registered for this event"));
        if(r.getStatus()!=RegistrationStatus.REGISTERED)throw conflict("Your registration is already cancelled");r.cancel();
        return map(r.getEvent(),u.getId(),counts(List.of(eventId)),bookmarkIds(email));
    }
    public EventResponse bookmark(Long eventId,String email){Event e=find(eventId);AppUser u=user(email);if(bookmarks.findByEventIdAndUserId(eventId,u.getId()).isEmpty())bookmarks.save(new EventBookmark(e,u));return map(e,u.getId(),counts(List.of(eventId)),Set.of(eventId));}
    public void unbookmark(Long eventId,String email){AppUser u=user(email);bookmarks.findByEventIdAndUserId(eventId,u.getId()).ifPresent(bookmarks::delete);}
    public void cancelParticipant(Long eventId,Long registrationId,String email,boolean admin){Event e=find(eventId);authorizeOrganizer(e,email,admin);EventRegistration r=registrations.findById(registrationId).orElseThrow(()->notFound("Registration not found"));if(!r.getEvent().getId().equals(eventId))throw notFound("Registration not found");if(r.getStatus()==RegistrationStatus.REGISTERED){r.cancel();notifications.save(new Notification(r.getUser(),"REGISTRATION_CANCELLED","Your registration for "+e.getTitle()+" was cancelled by the organizer",e));}}
    @Transactional(readOnly=true)
    public List<EventResponse> savedEvents(String email){AppUser u=user(email);List<Event> list=bookmarks.findByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(EventBookmark::getEvent).toList();return list.stream().map(e->map(e,u.getId(),counts(List.of(e.getId())),Set.of(e.getId()))).toList();}
    @Transactional(readOnly=true)
    public List<RegistrationResponse> registrationsForUser(String email){AppUser u=user(email);return registrations.findByUserIdOrderByRegisteredAtDesc(u.getId()).stream().map(this::registrationDto).toList();}
    @Transactional(readOnly=true)
    public List<RegistrationResponse> registrationsForEvent(Long id,String email,boolean admin){Event e=find(id);authorizeOrganizer(e,email,admin);return registrations.findByEventIdAndStatusOrderByRegisteredAtDesc(id,RegistrationStatus.REGISTERED).stream().map(this::registrationDto).toList();}
    public ReviewResponse review(Long eventId,String email,ReviewRequest request){
        Event e=find(eventId);AppUser u=user(email);if(!e.getEndsAt().isBefore(Instant.now()))throw conflict("Reviews open after the event has ended");
        if(registrations.findByEventIdAndUserId(eventId,u.getId()).filter(r->r.getStatus()==RegistrationStatus.REGISTERED).isEmpty())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only event attendees can leave a review");
        EventReview review=reviews.findByEventIdAndUserId(eventId,u.getId()).orElse(null);
        if(review==null)review=reviews.save(new EventReview(e,u,request.rating(),cleanComment(request.comment())));else review.update(request.rating(),cleanComment(request.comment()));
        return reviewDto(review);
    }
    @Transactional(readOnly=true)
    public List<ReviewResponse> eventReviews(Long eventId){find(eventId);return reviews.findByEventIdOrderByCreatedAtDesc(eventId).stream().map(this::reviewDto).toList();}
    @Transactional(readOnly=true)
    public RatingSummary ratingSummary(Long eventId){find(eventId);return ratingSummaryFast(eventId);}

    private PageResponse<EventResponse> pageResponse(Page<Event> page,String email){
        List<Long> ids=page.getContent().stream().map(Event::getId).toList();Map<Long,Long> counts=counts(ids);Set<Long> saved=bookmarkIds(email);Long uid=userId(email);
        return new PageResponse<>(page.getContent().stream().map(e->map(e,uid,counts,saved)).toList(),page.getNumber(),page.getSize(),page.getTotalElements(),page.getTotalPages());
    }
    private EventResponse map(Event e,Long userId,Map<Long,Long> counts,Set<Long> saved){
        long count=counts.getOrDefault(e.getId(),0L);boolean joined=userId!=null&&registrations.findByEventIdAndUserId(e.getId(),userId).map(r->r.getStatus()==RegistrationStatus.REGISTERED).orElse(false);
        CategoryResponse category=e.getCategory()==null?null:new CategoryResponse(e.getCategory().getId(),e.getCategory().getName(),e.getCategory().getSlug(),e.getCategory().getDescription());
        RatingSummary rating=ratingSummaryFast(e.getId());
        return new EventResponse(e.getId(),e.getTitle(),e.getDescription(),e.getLocation(),e.getStartsAt(),e.getEndsAt(),e.getCapacity(),(int)count,Math.max(0,e.getCapacity()-(int)count),joined,saved.contains(e.getId()),e.getOrganizer().getId(),e.getOrganizer().getName(),category,e.getEventType(),e.getPosterUrl(),e.getRegistrationDeadline(),e.getStatus(),rating.average(),rating.count());
    }
    private RatingSummary ratingSummaryFast(Long id){List<Object[]> rows=reviews.ratingSummary(id);Object[] row=rows.isEmpty()?new Object[]{0d,0L}:rows.get(0);return new RatingSummary(row[0]==null?0:((Number)row[0]).doubleValue(),((Number)row[1]).longValue());}
    private Map<Long,Long> counts(List<Long> ids){if(ids.isEmpty())return Map.of();Map<Long,Long> result=new HashMap<>();registrations.countByEventIdsAndStatus(ids,RegistrationStatus.REGISTERED).forEach(row->result.put((Long)row[0],(Long)row[1]));return result;}
    private Set<Long> bookmarkIds(String email){if(email==null)return Set.of();return users.findByEmailIgnoreCase(email).map(u->bookmarks.findByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(b->b.getEvent().getId()).collect(java.util.stream.Collectors.toSet())).orElse(Set.of());}
    private void apply(Event e,EventRequest r,EventStatus previous){EventCategory category=r.categoryId()==null?null:categories.findById(r.categoryId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown category"));e.update(r.title().trim(),r.description().trim(),r.location().trim(),r.startsAt(),r.endsAt(),r.capacity(),category,r.eventType()==null?EventType.IN_PERSON:r.eventType(),r.registrationDeadline(),r.status()==null?(previous==null?EventStatus.PUBLISHED:previous):r.status());}
    private void validate(EventRequest r){if(!r.endsAt().isAfter(r.startsAt()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"End time must be after start time");if(r.registrationDeadline()!=null&&!r.registrationDeadline().isBefore(r.startsAt()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Registration deadline must be before the event starts");}
    private String clean(String s){return s==null||s.isBlank()?null:s.trim();} private String cleanComment(String s){return s==null||s.isBlank()?null:s.trim();}
    private RegistrationResponse registrationDto(EventRegistration r){Event e=r.getEvent();AppUser u=r.getUser();return new RegistrationResponse(r.getId(),e.getId(),e.getTitle(),u.getId(),u.getName(),u.getEmail(),e.getStartsAt(),e.getLocation(),e.getPosterUrl(),r.getStatus().name(),r.getRegisteredAt(),r.getCancelledAt());}
    private ReviewResponse reviewDto(EventReview r){return new ReviewResponse(r.getId(),r.getEvent().getId(),r.getUser().getId(),r.getUser().getName(),r.getRating(),r.getComment(),r.getCreatedAt());}
    private void authorizeOrganizer(Event e,String email,boolean admin){if(!admin&&!e.getOrganizer().getEmail().equalsIgnoreCase(email))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"You can only manage your own events");}
    private Event find(Long id){return events.findById(id).orElseThrow(()->notFound("Event not found"));}
    private AppUser user(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"User not found"));}
    private Long userId(String email){return email==null?null:users.findByEmailIgnoreCase(email).map(AppUser::getId).orElse(null);}
    private ResponseStatusException notFound(String message){return new ResponseStatusException(HttpStatus.NOT_FOUND,message);}
    private ResponseStatusException conflict(String message){return new ResponseStatusException(HttpStatus.CONFLICT,message);}
}
