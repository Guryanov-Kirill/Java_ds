package com.example.helpdesk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record CreateCommentRequest(@NotBlank @Schema(example = "Проверяем подключение") String text) {
}
