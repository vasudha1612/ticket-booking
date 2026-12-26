package com.ticketbooking.ticketbooking.repository;

import com.ticketbooking.ticketbooking.entity.Ticket;
import com.ticketbooking.ticketbooking.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket,Long> {

    Optional<Ticket> findByCode(String code);

    Optional<Ticket> findByRegistration_Id(Long registrationId);

    List<Ticket> findByUser_IdOrderByIssuedAtDesc(Long userId);

    long countByEvent_IdAndStatus(Long eventId, TicketStatus status);

    @Modifying
    @Query("Update Ticket t set t.status = :newStatus, t.checkedInAt = :now "
    + "where t.code = :code and t.status = :expected")

    int checkIn(@Param("code") String code,
                @Param("expected") TicketStatus expected,
                @Param("newStatus") TicketStatus newStatus,
                @Param("now") LocalDateTime now);


}
