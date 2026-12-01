package com.example.events.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class EventDtos {
    private EventDtos() {}
    public record EventRequest(@NotBlank @Size(max=140) String title,@NotBlank @Size(max=4000) String description,
      @NotBlank @Size(max=160) String location,@NotNull Instant startsAt,@NotNull Instant endsAt,@NotNull @Min(1) Integer capacity) {}
    public record EventResponse(Long id,String title,String description,String location,Instant startsAt,Instant endsAt,
      int capacity,int attendeeCount,boolean joined,Long organizerId,String organizerName,List<String> attendees) {}
}
