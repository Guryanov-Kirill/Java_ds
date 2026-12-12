package com.example.helpdesk.dto;

import com.example.helpdesk.model.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull TicketStatus status) {
}
