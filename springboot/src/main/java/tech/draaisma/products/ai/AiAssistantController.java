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

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Validated
@Slf4j
public class AiAssistantController {
  private final AiAssistantService assistantService;
  private final AiAvailabilityService availabilityService;

  @GetMapping("/status")
  public AiAvailabilityService.AvailabilityResponse status() {
    return availabilityService.getStatus();
  }

  @PostMapping("/chat")
  public AiChatResponse chat(@Valid @RequestBody AiChatRequest request) {
    return assistantService.chat(request);
  }

  @ExceptionHandler(AiUnavailableException.class)
  public ResponseEntity<ErrorResponse> handleUnavailable() {
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(new ErrorResponse(ConstantsUtil.AI_UNAVAILABLE_ERROR));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleInvalidRequest() {
    log.warn("AI chat request rejected because the conversation is invalid.");
    return ResponseEntity.badRequest().body(new ErrorResponse(ConstantsUtil.CHAT_REQUEST_INVALID_ERROR));
  }

  @ExceptionHandler(ToolExecutionException.class)
  public ResponseEntity<ErrorResponse> handleToolFailure(ToolExecutionException exception) {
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
        .body(new ErrorResponse("The product search failed. Please try again."));
  }

  public record ErrorResponse(String message) {
  }
}
