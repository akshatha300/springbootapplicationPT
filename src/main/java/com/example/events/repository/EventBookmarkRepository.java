package com.example.events.repository;

import com.example.events.entity.EventBookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EventBookmarkRepository extends JpaRepository<EventBookmark,Long> {
    Optional<EventBookmark> findByEventIdAndUserId(Long eventId,Long userId);
    List<EventBookmark> findByUserIdOrderByCreatedAtDesc(Long userId);
}
