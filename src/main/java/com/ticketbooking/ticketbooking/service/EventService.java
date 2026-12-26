package com.ticketbooking.ticketbooking.service;

import com.ticketbooking.ticketbooking.dto.EventRequest;
import com.ticketbooking.ticketbooking.entity.*;
import com.ticketbooking.ticketbooking.repository.EventRepository;
import com.ticketbooking.ticketbooking.repository.RegistrationRepository;
import com.ticketbooking.ticketbooking.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;

    public EventService(EventRepository eventRepository,
                        UserRepository userRepository,
                        RegistrationRepository registrationRepository) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.registrationRepository = registrationRepository;
    }

    public List<Event> getEvents() {
        return eventRepository.findByStatus(EventStatus.PUBLISHED);
    }

    public Event getPublishedEvent(Long id) {
        return eventRepository.findById(id)
                .filter(e -> e.getStatus() == EventStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }

    public List<Event> searchEvents(String q, EventCategory category, String location,
                                    LocalDate from, LocalDate to, String sort) {
        Specification<Event> spec = (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(cb.equal(root.get("status"), EventStatus.PUBLISHED));
            if (q != null && !q.isBlank()) {
                conditions.add(cb.like(cb.lower(root.get("name")),
                        "%" + q.trim().toLowerCase() + "%"));
            }
            if (category != null) {
                conditions.add(cb.equal(root.get("category"), category));
            }
            if (location != null && !location.isBlank()) {
                conditions.add(cb.like(cb.lower(root.get("venue")),
                        "%" + location.trim().toLowerCase() + "%"));
            }
            if (from != null) {
                conditions.add(cb.greaterThanOrEqualTo(root.get("startTime"), from.atStartOfDay()));
            }
            if (to != null) {
                conditions.add(cb.lessThan(root.get("startTime"), to.plusDays(1).atStartOfDay()));
            }
            return cb.and(conditions.toArray(new Predicate[0]));
        };
        Sort order = "name".equalsIgnoreCase(sort)
                ? Sort.by("name").ascending()
                : Sort.by("startTime").ascending();
        return eventRepository.findAll(spec, order);
    }

    public Event createEvent(EventRequest request, Long userId) {
        checkTimes(request);
        Event event = new Event();
        applyFields(event, request);
        event.setSeatingType(request.getSeatingType() != null
                ? request.getSeatingType() : SeatingType.GENERAL_ADMISSION);
        event.setStatus(EventStatus.DRAFT);
        event.setOrganiser(userRepository.getReferenceById(userId));
        return eventRepository.save(event);
    }

    @Transactional
    public Event updateEvent(Long id, EventRequest request, Long userId, boolean isAdmin) {
        // Lock the event so a registration cannot slip in while capacity is being changed
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        requireOwner(event, userId, isAdmin);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A cancelled event cannot be edited");
        }
        checkTimes(request);
        if (request.getCapacity() != null) {
            long registered = registrationRepository
                    .countByEvent_IdAndStatus(id, RegistrationStatus.CONFIRMED);
            if (request.getCapacity() < registered) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Capacity cannot be lower than the " + registered + " current registrations");
            }
        }
        applyFields(event, request);   // seating type is deliberately not editable
        return eventRepository.save(event);
    }

    public Event publishEvent(Long id, Long userId, boolean isAdmin) {
        Event event = findOwnedEvent(id, userId, isAdmin);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A cancelled event cannot be published");
        }
        event.setStatus(EventStatus.PUBLISHED);
        return eventRepository.save(event);
    }

    public Event cancelEvent(Long id, Long userId, boolean isAdmin) {
        Event event = findOwnedEvent(id, userId, isAdmin);
        event.setStatus(EventStatus.CANCELLED);
        return eventRepository.save(event);
    }

    private void applyFields(Event event, EventRequest request) {
        event.setName(request.getName());
        event.setVenue(request.getVenue());
        event.setDescription(request.getDescription());
        event.setCategory(request.getCategory());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());
        event.setRegistrationDeadline(request.getRegistrationDeadline());
        event.setCapacity(request.getCapacity());
    }

    private void checkTimes(EventRequest request) {
        if (request.getEndTime().isBefore(request.getStartTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
        if (request.getRegistrationDeadline() != null
                && request.getRegistrationDeadline().isAfter(request.getStartTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Registration deadline must be before the event starts");
        }
    }

    private Event findOwnedEvent(Long id, Long userId, boolean isAdmin) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        requireOwner(event, userId, isAdmin);
        return event;
    }

    private void requireOwner(Event event, Long userId, boolean isAdmin) {
        boolean isOwner = event.getOrganiser() != null
                && event.getOrganiser().getId().equals(userId);
        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this event");
        }
    }
}