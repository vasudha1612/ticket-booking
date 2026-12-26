package com.ticketbooking.ticketbooking.dto;

import java.util.List;

public record OrganiserDashboard(long totalEvents, long published, long drafts, long cancelled,
                                 long totalRegistrations, long totalCheckedIn,
                                 List<EventStats> events) {
}