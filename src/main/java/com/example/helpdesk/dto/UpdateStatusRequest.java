package com.example.helpdesk.dto;

import com.example.helpdesk.model.TicketStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull @Schema(example = "IN_PROGRESS") TicketStatus status) {
}
