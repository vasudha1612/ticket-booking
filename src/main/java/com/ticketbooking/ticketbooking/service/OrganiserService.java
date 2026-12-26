package com.ticketbooking.ticketbooking.service;

import com.ticketbooking.ticketbooking.dto.AttendeeResponse;
import com.ticketbooking.ticketbooking.dto.EventStats;
import com.ticketbooking.ticketbooking.dto.OrganiserDashboard;
import com.ticketbooking.ticketbooking.entity.*;
import com.ticketbooking.ticketbooking.repository.EventRepository;
import com.ticketbooking.ticketbooking.repository.RegistrationRepository;
import com.ticketbooking.ticketbooking.repository.TicketRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrganiserService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;

    public OrganiserService(EventRepository eventRepository,
                            RegistrationRepository registrationRepository,
                            TicketRepository ticketRepository) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public EventStats eventStats(Long eventId, Long userId, boolean isAdmin) {
        return toStats(ownedEvent(eventId, userId, isAdmin));
    }

    @Transactional(readOnly = true)
    public List<AttendeeResponse> attendees(Long eventId, Long userId, boolean isAdmin) {
        ownedEvent(eventId, userId, isAdmin);
        return registrationRepository
                .findByEvent_IdAndStatusOrderByCreatedAtAsc(eventId, RegistrationStatus.CONFIRMED)
                .stream()
                .map(r -> {
                    Ticket t = ticketRepository.findByRegistration_Id(r.getId()).orElse(null);
                    return new AttendeeResponse(r.getId(), r.getUser().getName(), r.getUser().getEmail(),
                            t == null ? null : t.getCode(), t == null ? null : t.getStatus());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Event> myEvents(Long userId) {
        return eventRepository.findByOrganiser_IdOrderByStartTimeDesc(userId);
    }

    @Transactional(readOnly = true)
    public OrganiserDashboard dashboard(Long userId) {
        List<Event> events = eventRepository.findByOrganiser_IdOrderByStartTimeDesc(userId);
        List<EventStats> stats = events.stream().map(this::toStats).toList();
        return new OrganiserDashboard(
                events.size(),
                events.stream().filter(e -> e.getStatus() == EventStatus.PUBLISHED).count(),
                events.stream().filter(e -> e.getStatus() == EventStatus.DRAFT).count(),
                events.stream().filter(e -> e.getStatus() == EventStatus.CANCELLED).count(),
                stats.stream().mapToLong(EventStats::registered).sum(),
                stats.stream().mapToLong(EventStats::checkedIn).sum(),
                stats);
    }

    private Event ownedEvent(Long eventId, Long userId, boolean isAdmin) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        boolean isOwner = event.getOrganiser() != null
                && event.getOrganiser().getId().equals(userId);
        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this event");
        }
        return event;
    }

    private EventStats toStats(Event e) {
        long registered = registrationRepository
                .countByEvent_IdAndStatus(e.getId(), RegistrationStatus.CONFIRMED);
        long checkedIn = ticketRepository
                .countByEvent_IdAndStatus(e.getId(), TicketStatus.CHECKED_IN);
        Long remaining = null;                       // null means unlimited
        if (e.getCapacity() != null) {
            remaining = Math.max(0L, e.getCapacity() - registered);
        }
        double percent = registered == 0 ? 0.0 : Math.round(checkedIn * 1000.0 / registered) / 10.0;
        return new EventStats(e.getId(), e.getName(), e.getStatus(), e.getCapacity(),
                registered, remaining, checkedIn, percent);
    }
}