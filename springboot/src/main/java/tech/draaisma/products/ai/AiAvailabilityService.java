package tech.draaisma.products.ai;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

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
  private CompletableFuture<Void> probeInFlight;
  private long stateVersion;
  private long probeVersion;

  public AvailabilityResponse getStatus() {
    CompletableFuture<Void> probe;
    boolean startProbe = false;
    long expectedVersion = 0;
    synchronized (this) {
      if (!properties.isEnabled()) {
        stateVersion++;
        updateStatus(Status.DISABLED);
        return response();
      }
      if (properties.getApiKey().isBlank()) {
        stateVersion++;
        logMissingKey();
        updateStatus(Status.PROVIDER_UNAVAILABLE);
        return response();
      }
      missingKeyLogged = false;

      var now = Instant.now();
      if (probeInFlight != null) {
        if (stateVersion != probeVersion && !isProbeDue(now)) {
          return response();
        }
        probe = probeInFlight;
      } else {
        if (!isProbeDue(now)) {
          return response();
        }
        lastProbeAt = now;
        probe = new CompletableFuture<>();
        probeInFlight = probe;
        expectedVersion = stateVersion;
        probeVersion = stateVersion;
        startProbe = true;
      }
    }

    if (startProbe) {
      try {
        probeProvider(expectedVersion);
      } catch (RuntimeException | Error exception) {
        log.error("AI availability probe failed unexpectedly ({}).", exception.getClass().getSimpleName());
        probe.completeExceptionally(exception);
        throw exception;
      } finally {
        synchronized (this) {
          probeInFlight = null;
        }
      }
      probe.complete(null);
    } else {
      probe.join();
    }
    synchronized (this) {
      return response();
    }
  }

  public synchronized void recordSuccess() {
    stateVersion++;
    updateStatus(Status.ONLINE);
    retryAt = null;
    lastProbeAt = Instant.now();
  }

  public synchronized void recordFailure(LlmProviderException exception) {
    stateVersion++;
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
    stateVersion++;
    updateStatus(Status.PROVIDER_UNAVAILABLE);
    retryAt = null;
    lastProbeAt = Instant.now();
  }

  private void logMissingKey() {
    if (!missingKeyLogged) {
      log.warn("AI assistant is unavailable because the provider API key is not configured.");
      missingKeyLogged = true;
    }
  }

  private boolean isProbeDue(Instant now) {
    if (status == Status.RATE_LIMITED) {
      return retryAt == null || !now.isBefore(retryAt);
    }
    return lastProbeAt == null || !now.isBefore(lastProbeAt.plus(properties.getStatusRefreshInterval()));
  }

  private void probeProvider(long expectedVersion) {
    log.info("Checking AI provider availability.");
    boolean available;
    try {
      available = llmProvider.probe();
    } catch (LlmProviderException exception) {
      log.warn("AI availability probe failed: {}.", exception.getFailure());
      synchronized (this) {
        if (stateVersion == expectedVersion) {
          recordFailure(exception);
        }
      }
      return;
    }
    if (!available) {
      log.warn("AI availability probe returned no valid completion.");
    }
    synchronized (this) {
      if (stateVersion != expectedVersion) {
        log.debug("Ignoring an outdated AI availability probe result.");
        return;
      }
      if (available) {
        log.info("AI availability probe succeeded.");
        updateStatus(Status.ONLINE);
        retryAt = null;
      } else {
        recordInvalidResponse();
      }
    }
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
