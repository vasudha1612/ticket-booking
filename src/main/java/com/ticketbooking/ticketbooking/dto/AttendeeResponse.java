package com.ticketbooking.ticketbooking.dto;

import com.ticketbooking.ticketbooking.entity.TicketStatus;

public record AttendeeResponse(Long registrationId, String name, String email,
                               String ticketCode, TicketStatus ticketStatus) {
}