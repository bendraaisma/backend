package tech.draaisma.ai;

import java.time.Instant;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAvailabilityService {
  public enum Status {
    ONLINE,
    RATE_LIMITED,
    QUOTA_EXCEEDED,
    PROVIDER_UNAVAILABLE,
    DISABLED
  }

  public record AvailabilityResponse(boolean available, Status status, String message) {
  }

  private final AiProperties properties;
  private final LlmProvider llmProvider;
  private Status status = Status.PROVIDER_UNAVAILABLE;
  private Instant retryAt;
  private Instant lastProbeAt;
  private boolean missingKeyLogged;

  public synchronized AvailabilityResponse getStatus() {
    if (!properties.isEnabled()) {
      updateStatus(Status.DISABLED);
      return response();
    }
    if (properties.getApiKey().isBlank()) {
      if (!missingKeyLogged) {
        log.warn("AI assistant is unavailable because the provider API key is not configured.");
        missingKeyLogged = true;
      }
      updateStatus(Status.PROVIDER_UNAVAILABLE);
      return response();
    }
    missingKeyLogged = false;

    Instant now = Instant.now();
    if (status == Status.RATE_LIMITED && retryAt != null && now.isBefore(retryAt)) {
      return response();
    }
    if (status != Status.RATE_LIMITED && lastProbeAt != null
        && now.isBefore(lastProbeAt.plus(properties.getStatusRefreshInterval()))) {
      return response();
    }

    lastProbeAt = now;
    log.info("Checking AI provider availability.");
    try {
      if (!llmProvider.probe()) {
        log.warn("AI availability probe returned no valid completion.");
        recordInvalidResponse();
        return response();
      }
      updateStatus(Status.ONLINE);
      retryAt = null;
    } catch (LlmProviderException exception) {
      log.warn("AI availability probe failed: {}.", exception.getFailure());
      recordFailure(exception);
    }
    return response();
  }

  public synchronized void recordSuccess() {
    updateStatus(Status.ONLINE);
    retryAt = null;
    lastProbeAt = Instant.now();
  }

  public synchronized void recordFailure(LlmProviderException exception) {
    lastProbeAt = Instant.now();
    switch (exception.getFailure()) {
      case RATE_LIMITED -> {
        updateStatus(Status.RATE_LIMITED);
        retryAt = Instant.now().plus(
            exception.getRetryAfter() == null ? properties.getRateLimitCooldown() : exception.getRetryAfter());
      }
      case QUOTA_EXCEEDED -> {
        updateStatus(Status.QUOTA_EXCEEDED);
        retryAt = null;
      }
      case UNAVAILABLE -> {
        updateStatus(Status.PROVIDER_UNAVAILABLE);
        retryAt = null;
      }
    }
  }

  public synchronized void recordInvalidResponse() {
    updateStatus(Status.PROVIDER_UNAVAILABLE);
    retryAt = null;
    lastProbeAt = Instant.now();
  }

  private void updateStatus(Status newStatus) {
    if (status != newStatus) {
      log.info("AI availability changed from {} to {}.", status, newStatus);
      status = newStatus;
    }
  }

  private AvailabilityResponse response() {
    String message = switch (status) {
      case ONLINE, DISABLED -> null;
      case RATE_LIMITED -> ConstantsUtil.RATE_LIMITED_MESSAGE;
      case QUOTA_EXCEEDED -> ConstantsUtil.QUOTA_EXCEEDED_MESSAGE;
      case PROVIDER_UNAVAILABLE -> ConstantsUtil.PROVIDER_UNAVAILABLE_MESSAGE;
    };
    return new AvailabilityResponse(status == Status.ONLINE, status, message);
  }
}
