package com.ticketbooking.ticketbooking.controller;

import com.ticketbooking.ticketbooking.entity.Event;
import com.ticketbooking.ticketbooking.entity.EventCategory;
import com.ticketbooking.ticketbooking.service.EventService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import com.ticketbooking.ticketbooking.dto.EventRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/events")
    public List<Event> getEvents(@RequestParam(required = false)String q,
                                 @RequestParam(required = false) EventCategory category,
                                 @RequestParam(required = false) String location,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE )LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
                                 @RequestParam(required = false) String sort) {
        return eventService.searchEvents(q,category,location,from,to,sort);

    }

    @PostMapping("/events")
    public Event createEvent(@Valid @RequestBody EventRequest request,
                             @AuthenticationPrincipal Jwt jwt) {
        return eventService.createEvent(request, userId(jwt));
    }

    @PatchMapping("/events/{id}/publish")
    public Event publishEvent(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return eventService.publishEvent(id, userId(jwt), isAdmin(jwt));
    }

    @PatchMapping("/events/{id}/cancel")
    public Event cancelEvent(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return eventService.cancelEvent(id, userId(jwt), isAdmin(jwt));
    }
    @GetMapping("/events/{id}")
    public Event getEvent(@PathVariable Long id) {
        return eventService.getPublishedEvent(id);
    }

    @PutMapping("/events/{id}")
    public Event updateEvent(@PathVariable Long id,
                             @Valid @RequestBody EventRequest request,
                             @AuthenticationPrincipal Jwt jwt) {
        return eventService.updateEvent(id, request, userId(jwt), isAdmin(jwt));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());   // the user id stored in the token
    }

    private boolean isAdmin(Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"));
    }
}