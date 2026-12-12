package com.example.events.repository;
import com.example.events.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.example.events.entity.RegistrationStatus;
import com.example.events.entity.EventStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface EventRepository extends JpaRepository<Event,Long>, JpaSpecificationExecutor<Event> {
    List<Event> findAllByOrderByStartsAtAsc();
    List<Event> findByOrganizerIdOrderByStartsAtAsc(Long organizerId);
    List<Event> findByOrganizerId(Long organizerId);
    long countByStatus(EventStatus status);
    long countByOrganizerId(Long organizerId);
    long countByOrganizerIdAndStatus(Long organizerId,EventStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id=:id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);

    @Modifying @Query(value="delete from event_attendees where event_id=:id",nativeQuery=true)
    void deleteLegacyAttendeeLinks(@Param("id") Long id);

    @Query(value="""
        select e from Event e left join e.registrations r on r.status=:active
        where e.status=:published and e.startsAt>=:now
          and (:term is null or lower(e.title) like lower(concat('%',:term,'%')) or lower(e.description) like lower(concat('%',:term,'%')))
          and (:location is null or lower(e.location) like lower(concat('%',:location,'%')))
          and (:categoryId is null or e.category.id=:categoryId)
          and (:eventType is null or e.eventType=:eventType)
          and (:fromDate is null or e.startsAt>=:fromDate)
          and (:toDate is null or e.startsAt<:toDate)
        group by e order by count(r.id) desc, e.startsAt asc
        """, countQuery="""
        select count(e) from Event e where e.status=:published and e.startsAt>=:now
          and (:term is null or lower(e.title) like lower(concat('%',:term,'%')) or lower(e.description) like lower(concat('%',:term,'%')))
          and (:location is null or lower(e.location) like lower(concat('%',:location,'%')))
          and (:categoryId is null or e.category.id=:categoryId)
          and (:eventType is null or e.eventType=:eventType)
          and (:fromDate is null or e.startsAt>=:fromDate)
          and (:toDate is null or e.startsAt<:toDate)
        """)
    Page<Event> searchPopular(@Param("active") RegistrationStatus active,@Param("published") EventStatus published,
        @Param("now") java.time.Instant now,@Param("term") String term,@Param("location") String location,
        @Param("categoryId") Long categoryId,@Param("eventType") com.example.events.entity.EventType eventType,
        @Param("fromDate") java.time.Instant fromDate,@Param("toDate") java.time.Instant toDate,Pageable pageable);
}
