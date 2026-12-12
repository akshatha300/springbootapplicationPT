package com.example.events.repository;

import com.example.events.entity.EventReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EventReviewRepository extends JpaRepository<EventReview,Long> {
    List<EventReview> findByEventIdOrderByCreatedAtDesc(Long eventId);
    Optional<EventReview> findByEventIdAndUserId(Long eventId,Long userId);
    @Query("select avg(r.rating),count(r.id) from EventReview r where r.event.id=:eventId")
    List<Object[]> ratingSummary(@Param("eventId") Long eventId);
    long countByEventOrganizerId(Long organizerId);
}
