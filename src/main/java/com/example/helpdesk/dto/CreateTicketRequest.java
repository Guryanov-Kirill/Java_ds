package com.example.helpdesk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record CreateTicketRequest(
        @NotBlank @Schema(example = "Не работает VPN") String title,
        @NotBlank @Schema(example = "Не удаётся подключиться к сети") String description) {
}
