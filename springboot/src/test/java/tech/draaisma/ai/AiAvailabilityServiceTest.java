package tech.draaisma.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class AiAvailabilityServiceTest {
  @Test
  void disabledAssistantDoesNotCallTheProvider() {
    AiProperties properties = new AiProperties();
    properties.setEnabled(false);
    LlmProvider provider = mock(LlmProvider.class);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);

    AiAvailabilityService.AvailabilityResponse response = service.getStatus();

    assertEquals(AiAvailabilityService.Status.DISABLED, response.status());
    assertEquals(false, response.available());
    verify(provider, never()).probe();
  }

  @Test
  void quotaFailureIsCachedUntilTheConfiguredRefreshInterval() {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setStatusRefreshInterval(Duration.ofHours(1));
    LlmProvider provider = mock(LlmProvider.class);
    when(provider.probe())
        .thenThrow(new LlmProviderException(LlmProviderException.Failure.QUOTA_EXCEEDED, null));
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);

    AiAvailabilityService.AvailabilityResponse first = service.getStatus();
    AiAvailabilityService.AvailabilityResponse second = service.getStatus();

    assertEquals(AiAvailabilityService.Status.QUOTA_EXCEEDED, first.status());
    assertEquals(first, second);
    verify(provider).probe();
  }

  @Test
  void checksProviderAgainAfterRateLimitCooldownAndRecoversOnSuccess() {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setRateLimitCooldown(Duration.ZERO);
    properties.setStatusRefreshInterval(Duration.ofHours(1));
    LlmProvider provider = mock(LlmProvider.class);
    when(provider.probe())
        .thenThrow(new LlmProviderException(LlmProviderException.Failure.RATE_LIMITED, null))
        .thenReturn(true);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);

    AiAvailabilityService.AvailabilityResponse limited = service.getStatus();
    AiAvailabilityService.AvailabilityResponse recovered = service.getStatus();

    assertEquals(AiAvailabilityService.Status.RATE_LIMITED, limited.status());
    assertEquals(AiAvailabilityService.Status.ONLINE, recovered.status());
    verify(provider, times(2)).probe();
  }

  @Test
  void logsAnInvalidProbeWithoutRepeatingTheCachedCheck() {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setStatusRefreshInterval(Duration.ofHours(1));
    LlmProvider provider = mock(LlmProvider.class);
    when(provider.probe()).thenReturn(false);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    Logger logger = (Logger) LoggerFactory.getLogger(AiAvailabilityService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      assertEquals(AiAvailabilityService.Status.PROVIDER_UNAVAILABLE, service.getStatus().status());
      int messageCount = appender.list.size();
      service.getStatus();

      assertEquals(messageCount, appender.list.size());
      assertTrue(appender.list.stream()
          .anyMatch(event -> event.getFormattedMessage().contains("no valid completion")));
      verify(provider).probe();
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  @Test
  void logsMissingKeyOnlyOnceDuringRepeatedStatusChecks() {
    AiProperties properties = new AiProperties();
    LlmProvider provider = mock(LlmProvider.class);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    Logger logger = (Logger) LoggerFactory.getLogger(AiAvailabilityService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      service.getStatus();
      service.getStatus();

      assertEquals(1, appender.list.size());
      assertTrue(appender.list.getFirst().getFormattedMessage().contains("API key is not configured"));
      verify(provider, never()).probe();
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }
}
