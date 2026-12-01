package com.example.events.repository;
import com.example.events.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface EventRepository extends JpaRepository<Event,Long> {
    List<Event> findAllByOrderByStartsAtAsc();
    List<Event> findByOrganizerIdOrderByStartsAtAsc(Long organizerId);
    List<Event> findDistinctByAttendees_IdOrderByStartsAtAsc(Long userId);
}
