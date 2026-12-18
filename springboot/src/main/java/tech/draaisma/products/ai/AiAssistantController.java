package tech.draaisma.products.ai;

import java.sql.SQLException;

import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Validated
@Slf4j
@Tag(name = "Ai Assistants")
public class AiAssistantController {
  private final AiAssistantService assistantService;
  private final AiAvailabilityService availabilityService;

  @GetMapping("/status")
  @Operation(summary = "Get AI assistant availability")
  @ApiResponse(responseCode = "200", description = "Current assistant availability.",
      content = @Content(mediaType = "application/json", schema = @Schema(implementation = AiAvailabilityService.Availability.class)))
  public AiAvailabilityService.Availability status() {
    return availabilityService.getStatus();
  }

  @PostMapping("/chat")
  @Operation(summary = "Chat with the product assistant",
      description = "Messages must end with a user message and contain at most 12,000 characters in total.")
  @ApiResponse(responseCode = "200", description = "Assistant response and matching products.",
      content = @Content(mediaType = "application/json", schema = @Schema(implementation = AiChatResult.class)))
  @ApiResponse(responseCode = "400", description = "Invalid conversation or request body.", content = @Content)
  @ApiResponse(responseCode = "500", description = "Product search failed.",
      content = @Content(mediaType = "application/json", schema = @Schema(implementation = AiError.class)))
  @ApiResponse(responseCode = "503", description = "AI assistant or provider is unavailable.",
      content = @Content(mediaType = "application/json", schema = @Schema(implementation = AiError.class)))
  public AiChatResult chat(@Valid @RequestBody AiConversation request) {
    return assistantService.chat(request);
  }

  @ExceptionHandler(AiUnavailableException.class)
  public ResponseEntity<AiError> handleUnavailable() {
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(new AiError(ConstantsUtil.AI_UNAVAILABLE_ERROR));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<AiError> handleInvalidRequest() {
    log.warn("AI chat request rejected because the conversation is invalid.");
    return ResponseEntity.badRequest().body(new AiError(ConstantsUtil.CHAT_REQUEST_INVALID_ERROR));
  }

  @ExceptionHandler(ToolExecutionException.class)
  public ResponseEntity<AiError> handleToolFailure(ToolExecutionException exception) {
    Throwable cause = exception.getCause();
    if (cause instanceof DataAccessException dataAccessException) {
      Throwable databaseCause = dataAccessException.getMostSpecificCause();
      String sqlState = databaseCause instanceof SQLException sqlException ? sqlException.getSQLState() : null;
      log.error("Product search tool could not access the catalog ({}, SQL state {}).",
          cause.getClass().getSimpleName(), sqlState);
    } else if (cause instanceof ProductSearchTool.InvalidToolArgumentsException invalidArguments) {
      log.warn("AI product search received invalid criteria ({}).", invalidArguments.reason());
    } else {
      log.error("AI product search failed ({}).", cause == null ? "unknown" : cause.getClass().getSimpleName());
    }
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(new AiError("The product search failed. Please try again."));
  }

  public record AiError(String message) {
  }
}
