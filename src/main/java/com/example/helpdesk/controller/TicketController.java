package com.example.helpdesk.controller;

import com.example.helpdesk.dto.CommentResponse;
import com.example.helpdesk.dto.CreateCommentRequest;
import com.example.helpdesk.dto.CreateTicketRequest;
import com.example.helpdesk.dto.TicketResponse;
import com.example.helpdesk.dto.UpdateStatusRequest;
import com.example.helpdesk.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tickets")
@Tag(name = "Обращения", description = "Обращения в поддержку и комментарии к ним")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать обращение")
    @ApiResponse(responseCode = "201", description = "Обращение создано со статусом NEW",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TicketResponse.class)))
    @ApiResponse(responseCode = "400", description = "Некорректные данные обращения",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public TicketResponse createTicket(@Valid @RequestBody CreateTicketRequest request) {
        return service.createTicket(request);
    }

    @GetMapping
    @Operation(summary = "Получить список обращений")
    @ApiResponse(responseCode = "200", description = "Список обращений",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = TicketResponse.class))))
    public List<TicketResponse> listTickets() {
        return service.listTickets();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить обращение по идентификатору")
    @ApiResponse(responseCode = "200", description = "Обращение найдено",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TicketResponse.class)))
    @ApiResponse(responseCode = "400", description = "Некорректный идентификатор",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Обращение не найдено",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public TicketResponse getTicket(@PathVariable @Positive long id) {
        return service.getTicket(id);
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Изменить статус обращения")
    @ApiResponse(responseCode = "200", description = "Статус обновлён",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = TicketResponse.class)))
    @ApiResponse(responseCode = "400", description = "Некорректный идентификатор или статус",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Обращение не найдено",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public TicketResponse updateStatus(@PathVariable @Positive long id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить комментарий к обращению")
    @ApiResponse(responseCode = "201", description = "Комментарий добавлен",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = CommentResponse.class)))
    @ApiResponse(responseCode = "400", description = "Некорректный идентификатор или текст комментария",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Обращение не найдено",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public CommentResponse addComment(@PathVariable @Positive long id, @Valid @RequestBody CreateCommentRequest request) {
        return service.addComment(id, request);
    }

    @GetMapping("/{id}/comments")
    @Operation(summary = "Получить комментарии обращения")
    @ApiResponse(responseCode = "200", description = "Список комментариев",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = CommentResponse.class))))
    @ApiResponse(responseCode = "400", description = "Некорректный идентификатор",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Обращение не найдено",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public List<CommentResponse> listComments(@PathVariable @Positive long id) {
        return service.listComments(id);
    }
}
