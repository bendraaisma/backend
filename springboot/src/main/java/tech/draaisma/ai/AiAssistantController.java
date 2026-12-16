package tech.draaisma.ai;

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

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Validated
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
    return ResponseEntity.badRequest().body(new ErrorResponse(ConstantsUtil.CHAT_REQUEST_INVALID_ERROR));
  }

  public record ErrorResponse(String message) {
  }
}
