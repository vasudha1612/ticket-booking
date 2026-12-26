package com.ticketbooking.ticketbooking;

import com.ticketbooking.ticketbooking.dto.*;
import com.ticketbooking.ticketbooking.entity.EventCategory;
import com.ticketbooking.ticketbooking.repository.TicketRepository;
import com.ticketbooking.ticketbooking.repository.UserRepository;
import com.ticketbooking.ticketbooking.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrganiserFeaturesTest {

    @Autowired private EventService eventService;
    @Autowired private OrganiserService organiserService;
    @Autowired private RegistrationService registrationService;
    @Autowired private TicketService ticketService;
    @Autowired private ProfileService profileService;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private UserRepository userRepository;

    private EventRequest request(int capacity) {
        EventRequest r = new EventRequest();
        r.setName("Organiser Test Event");
        r.setVenue("Test Venue, Tokyo");
        r.setDescription("test");
        r.setCategory(EventCategory.TECH);
        r.setStartTime(LocalDateTime.now().plusDays(10));
        r.setEndTime(LocalDateTime.now().plusDays(10).plusHours(3));
        r.setRegistrationDeadline(LocalDateTime.now().plusDays(9));
        r.setCapacity(capacity);
        return r;
    }

    private Long publishedEvent(Long owner, int capacity) {
        Long id = eventService.createEvent(request(capacity), owner).getId();
        eventService.publishEvent(id, owner, false);
        return id;
    }

    private String registerNewAttendee(Long eventId) {
        Long attendee = TestUsers.create(userRepository);
        RegistrationResponse reg = registrationService.register(eventId, attendee);
        return ticketRepository.findByRegistration_Id(reg.id()).orElseThrow().getCode();
    }

    private int statusOf(Runnable action) {
        return assertThrows(ResponseStatusException.class, action::run).getStatusCode().value();
    }

    @Test
    void statsAttendeesAndDashboard() {
        Long owner = TestUsers.create(userRepository);
        Long other = TestUsers.create(userRepository);
        Long eventId = publishedEvent(owner, 3);

        String firstCode = registerNewAttendee(eventId);
        registerNewAttendee(eventId);
        ticketService.checkIn(firstCode, owner, false);

        EventStats stats = organiserService.eventStats(eventId, owner, false);
        assertEquals(2L, stats.registered());
        assertEquals(1L, stats.remaining().longValue());
        assertEquals(1L, stats.checkedIn());
        assertEquals(50.0, stats.attendancePercent(), 0.01);

        assertEquals(2, organiserService.attendees(eventId, owner, false).size());
        assertEquals(403, statusOf(() -> organiserService.attendees(eventId, other, false)));
        assertEquals(403, statusOf(() -> organiserService.eventStats(eventId, other, false)));

        OrganiserDashboard dashboard = organiserService.dashboard(owner);
        assertEquals(1L, dashboard.totalEvents());
        assertEquals(1L, dashboard.published());
        assertEquals(2L, dashboard.totalRegistrations());
        assertEquals(1L, dashboard.totalCheckedIn());
    }

    @Test
    void editEventRules() {
        Long owner = TestUsers.create(userRepository);
        Long other = TestUsers.create(userRepository);
        Long eventId = publishedEvent(owner, 5);
        registerNewAttendee(eventId);
        registerNewAttendee(eventId);

        // Capacity cannot drop below current registrations
        EventRequest tooSmall = request(1);
        assertEquals(409, statusOf(() -> eventService.updateEvent(eventId, tooSmall, owner, false)));

        // End before start is rejected
        EventRequest badTimes = request(5);
        badTimes.setEndTime(badTimes.getStartTime().minusHours(1));
        assertEquals(400, statusOf(() -> eventService.updateEvent(eventId, badTimes, owner, false)));

        // Another organiser cannot edit
        assertEquals(403, statusOf(() -> eventService.updateEvent(eventId, request(5), other, false)));

        // A valid edit by the owner works
        EventRequest good = request(8);
        good.setName("Renamed Event");
        assertEquals("Renamed Event", eventService.updateEvent(eventId, good, owner, false).getName());

        // A cancelled event cannot be edited
        eventService.cancelEvent(eventId, owner, false);
        assertEquals(409, statusOf(() -> eventService.updateEvent(eventId, request(8), owner, false)));
    }

    @Test
    void profileCanBeViewedAndRenamed() {
        Long userId = TestUsers.create(userRepository);
        assertEquals(userId, profileService.get(userId).getId());
        assertEquals("New Name", profileService.updateName(userId, "  New Name  ").getName());
    }
}