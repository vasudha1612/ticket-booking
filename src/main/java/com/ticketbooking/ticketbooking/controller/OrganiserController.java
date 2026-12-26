package com.ticketbooking.ticketbooking.controller;

import com.ticketbooking.ticketbooking.dto.AttendeeResponse;
import com.ticketbooking.ticketbooking.dto.EventStats;
import com.ticketbooking.ticketbooking.dto.OrganiserDashboard;
import com.ticketbooking.ticketbooking.entity.Event;
import com.ticketbooking.ticketbooking.service.OrganiserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class OrganiserController {

    private final OrganiserService organiserService;

    public OrganiserController(OrganiserService organiserService) {
        this.organiserService = organiserService;
    }

    @GetMapping("/organiser/dashboard")
    public OrganiserDashboard dashboard(@AuthenticationPrincipal Jwt jwt) {
        return organiserService.dashboard(userId(jwt));
    }

    @GetMapping("/organiser/events")
    public List<Event> myEvents(@AuthenticationPrincipal Jwt jwt) {
        return organiserService.myEvents(userId(jwt));
    }

    @GetMapping("/events/{id}/stats")
    public EventStats stats(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return organiserService.eventStats(id, userId(jwt), isAdmin(jwt));
    }

    @GetMapping("/events/{id}/attendees")
    public List<AttendeeResponse> attendees(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return organiserService.attendees(id, userId(jwt), isAdmin(jwt));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    private boolean isAdmin(Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"));
    }
}