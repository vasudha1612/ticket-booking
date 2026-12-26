package com.ticketbooking.ticketbooking.dto;

import com.ticketbooking.ticketbooking.entity.EventStatus;

public record EventStats(Long eventId, String name, EventStatus status, Integer capacity,
                         long registered, Long remaining, long checkedIn, double attendancePercent) {
}