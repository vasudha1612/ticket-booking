package com.ticketbooking.ticketbooking.repository;
import com.ticketbooking.ticketbooking.entity.Event;
import com.ticketbooking.ticketbooking.entity.RegistrationStatus;
import com.ticketbooking.ticketbooking.entity.Registration;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration,Long> {

    long countByEvent_IdAndStatus(Long eventId, RegistrationStatus status);

    Optional<Registration> findByUser_IdAndEvent_Id(Long userId, Long eventId);

    List<Registration> findByUser_IdOrderByCreatedAtDesc(Long userId);

    List<Registration> findByEvent_IdAndStatusOrderByCreatedAtAsc(Long eventId, RegistrationStatus status);
    @Lock (LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id =:id")
    Optional<Event> findByIDforUpdate(@Param("id")Long id);

}
