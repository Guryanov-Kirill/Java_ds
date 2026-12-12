package com.example.helpdesk.dto;

import com.example.helpdesk.model.TicketStatus;

import java.time.Instant;

public record TicketResponse(Long id, String title, String description, TicketStatus status, Instant createdAt) {
}
