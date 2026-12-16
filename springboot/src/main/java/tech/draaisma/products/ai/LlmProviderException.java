package tech.draaisma.products.ai;

import java.time.Duration;

public class LlmProviderException extends RuntimeException {
  public enum Failure {
    RATE_LIMITED,
    QUOTA_EXCEEDED,
    UNAVAILABLE
  }

  private final Failure failure;
  private final Duration retryAfter;

  public LlmProviderException(Failure failure, Duration retryAfter) {
    super("The AI provider request failed.");
    this.failure = failure;
    this.retryAfter = retryAfter;
  }

  public Failure getFailure() {
    return failure;
  }

  public Duration getRetryAfter() {
    return retryAfter;
  }
}
