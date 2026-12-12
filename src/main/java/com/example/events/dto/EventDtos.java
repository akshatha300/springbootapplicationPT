package com.example.events.dto;

import com.example.events.entity.EventStatus;
import com.example.events.entity.EventType;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class EventDtos {
    private EventDtos() {}
    public record EventRequest(@NotBlank @Size(max=140) String title,@NotBlank @Size(max=4000) String description,
        @NotBlank @Size(max=160) String location,@NotNull Instant startsAt,@NotNull Instant endsAt,
        @NotNull @Min(1) @Max(100000) Integer capacity,Long categoryId,EventType eventType,Instant registrationDeadline,EventStatus status) {}
    public record CategoryResponse(Long id,String name,String slug,String description) {}
    public record EventResponse(Long id,String title,String description,String location,Instant startsAt,Instant endsAt,
        int capacity,int attendeeCount,int availableSeats,boolean joined,boolean bookmarked,Long organizerId,String organizerName,
        CategoryResponse category,EventType eventType,String posterUrl,Instant registrationDeadline,EventStatus status,
        double averageRating,long reviewCount) {}
    public record PageResponse<T>(List<T> items,int page,int size,long totalItems,int totalPages) {}
    public record RegistrationResponse(Long id,Long eventId,String eventTitle,Long userId,String userName,String userEmail,Instant startsAt,String location,String posterUrl,
        String status,Instant registeredAt,Instant cancelledAt) {}
    public record ReviewRequest(@Min(1) @Max(5) int rating,@Size(max=2000) String comment) {}
    public record ReviewResponse(Long id,Long eventId,Long userId,String userName,int rating,String comment,Instant createdAt) {}
    public record RatingSummary(double average,long count) {}
    public record ProfileRequest(@Size(max=1000) String bio,@Size(max=160) String location,String name) {}
    public record ProfileResponse(Long id,String name,String email,String role,String bio,String location,String avatarUrl,Instant createdAt) {}
    public record NotificationResponse(Long id,String type,String message,Long eventId,Instant readAt,Instant createdAt) {}
    public record DashboardResponse(long totalRegistrations,long upcomingEvents,long pastEvents,long savedEvents,long unreadNotifications,List<RegistrationResponse> nextEvents) {}
    public record AdminStatsResponse(long users,long organizers,long events,long registrations,long reviews) {}
    public record UserAdminResponse(Long id,String name,String email,String role,boolean enabled,Instant createdAt) {}
    public record ActivityResponse(Long id,Long actorId,String actorName,String action,String targetType,Long targetId,String details,Instant createdAt) {}
    public record OrganizerStatsResponse(long totalEvents,long publishedEvents,long registrations,long upcomingEvents) {}
    public record RoleUpdateRequest(@NotNull com.example.events.entity.Role role) {}
    public record EnabledRequest(boolean enabled) {}
    public record PosterResponse(String posterUrl) {}
    public record AdminRegistrationResponse(Long id,Long eventId,String eventTitle,Long userId,String userName,String userEmail,String status,Instant registeredAt,Instant cancelledAt) {}
}
