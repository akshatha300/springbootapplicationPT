package com.example.events.repository;

import com.example.events.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration,Long> {
    Optional<EventRegistration> findByEventIdAndUserId(Long eventId,Long userId);
    List<EventRegistration> findByUserIdOrderByRegisteredAtDesc(Long userId);
    List<EventRegistration> findByUserIdAndStatusOrderByRegisteredAtDesc(Long userId,RegistrationStatus status);
    List<EventRegistration> findByEventIdAndStatusOrderByRegisteredAtDesc(Long eventId,RegistrationStatus status);
    long countByEventIdAndStatus(Long eventId,RegistrationStatus status);
    long countByStatus(RegistrationStatus status);
    long countByStatusAndUserId(RegistrationStatus status,Long userId);
    long countByUserIdAndStatusAndEventStartsAtAfter(Long userId,RegistrationStatus status,java.time.Instant time);
    long countByUserIdAndStatusAndEventEndsAtBefore(Long userId,RegistrationStatus status,java.time.Instant time);
    long countByEventOrganizerIdAndStatus(Long organizerId,RegistrationStatus status);
    long countByEventOrganizerIdAndStatusAndEventStartsAtAfter(Long organizerId,RegistrationStatus status,java.time.Instant time);
    Page<EventRegistration> findAllByOrderByRegisteredAtDesc(Pageable pageable);
    @Query("select r.event.id,count(r.id) from EventRegistration r where r.status=:status and r.event.id in :ids group by r.event.id")
    List<Object[]> countByEventIdsAndStatus(@Param("ids") List<Long> ids,@Param("status") RegistrationStatus status);
}
