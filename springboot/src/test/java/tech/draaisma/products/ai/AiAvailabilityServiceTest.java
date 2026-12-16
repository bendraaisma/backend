package tech.draaisma.products.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Level;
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
  void rateLimitCooldownTakesPriorityOverTheRefreshInterval() {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setStatusRefreshInterval(Duration.ZERO);
    LlmProvider provider = mock(LlmProvider.class);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    service.recordFailure(new LlmProviderException(
        LlmProviderException.Failure.RATE_LIMITED, Duration.ofHours(1)));

    assertEquals(AiAvailabilityService.Status.RATE_LIMITED, service.getStatus().status());
    verify(provider, never()).probe();
  }

  @Test
  void successfulChatClearsTheCooldownAndCachesOnlineStatus() {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setStatusRefreshInterval(Duration.ofHours(1));
    LlmProvider provider = mock(LlmProvider.class);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    service.recordFailure(new LlmProviderException(
        LlmProviderException.Failure.RATE_LIMITED, Duration.ofHours(1)));

    service.recordSuccess();

    assertEquals(AiAvailabilityService.Status.ONLINE, service.getStatus().status());
    verify(provider, never()).probe();
  }

  @Test
  void concurrentStatusChecksShareAnInFlightProbe() throws Exception {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    LlmProvider provider = mock(LlmProvider.class);
    var started = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    when(provider.probe()).thenAnswer(invocation -> {
      started.countDown();
      assertTrue(release.await(5, TimeUnit.SECONDS));
      return true;
    });
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var first = executor.submit(service::getStatus);
      assertTrue(started.await(2, TimeUnit.SECONDS));
      var second = executor.submit(service::getStatus);
      assertThrows(TimeoutException.class, () -> second.get(100, TimeUnit.MILLISECONDS));

      release.countDown();
      assertEquals(AiAvailabilityService.Status.ONLINE, first.get(2, TimeUnit.SECONDS).status());
      assertEquals(AiAvailabilityService.Status.ONLINE, second.get(2, TimeUnit.SECONDS).status());
      verify(provider).probe();
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
  }

  @Test
  void unexpectedProbeFailureReleasesWaitersAndAllowsRetry() throws Exception {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setStatusRefreshInterval(Duration.ZERO);
    LlmProvider provider = mock(LlmProvider.class);
    var started = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    when(provider.probe()).thenAnswer(invocation -> {
      started.countDown();
      assertTrue(release.await(5, TimeUnit.SECONDS));
      throw new IllegalStateException("private-provider-details");
    }).thenReturn(true);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    var executor = Executors.newFixedThreadPool(2);
    Logger logger = (Logger) LoggerFactory.getLogger(AiAvailabilityService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      var first = executor.submit(service::getStatus);
      assertTrue(started.await(2, TimeUnit.SECONDS));
      var second = executor.submit(service::getStatus);
      assertThrows(TimeoutException.class, () -> second.get(100, TimeUnit.MILLISECONDS));

      release.countDown();
      assertThrows(ExecutionException.class, () -> first.get(2, TimeUnit.SECONDS));
      assertThrows(ExecutionException.class, () -> second.get(2, TimeUnit.SECONDS));
      assertEquals(AiAvailabilityService.Status.ONLINE, service.getStatus().status());
      verify(provider, times(2)).probe();
      assertTrue(appender.list.stream().anyMatch(event -> event.getLevel() == Level.ERROR
          && event.getFormattedMessage().contains("failed unexpectedly (IllegalStateException)")));
      assertTrue(appender.list.stream().noneMatch(event ->
          event.getFormattedMessage().contains("private-provider-details") || event.getThrowableProxy() != null));
    } finally {
      release.countDown();
      executor.shutdownNow();
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  @Test
  void logsSuccessfulProbeAtInfoLevel() {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    LlmProvider provider = mock(LlmProvider.class);
    when(provider.probe()).thenReturn(true);
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    Logger logger = (Logger) LoggerFactory.getLogger(AiAvailabilityService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      service.getStatus();

      assertTrue(appender.list.stream().anyMatch(event -> event.getLevel() == Level.INFO
          && event.getFormattedMessage().contains("availability probe succeeded")));
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  @Test
  void newerSuccessIsNotBlockedOrOverwrittenByAnInvalidProbe() throws Exception {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    properties.setStatusRefreshInterval(Duration.ofHours(1));
    LlmProvider provider = mock(LlmProvider.class);
    var started = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    when(provider.probe()).thenAnswer(invocation -> {
      started.countDown();
      assertTrue(release.await(5, TimeUnit.SECONDS));
      return false;
    });
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var probe = executor.submit(service::getStatus);
      assertTrue(started.await(2, TimeUnit.SECONDS));
      executor.submit(service::recordSuccess).get(2, TimeUnit.SECONDS);
      assertEquals(AiAvailabilityService.Status.ONLINE, service.getStatus().status());

      release.countDown();
      assertEquals(AiAvailabilityService.Status.ONLINE, probe.get(2, TimeUnit.SECONDS).status());
      assertEquals(AiAvailabilityService.Status.ONLINE, service.getStatus().status());
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
  }

  @Test
  void newerRateLimitIsNotOverwrittenByASuccessfulProbe() throws Exception {
    AiProperties properties = new AiProperties();
    properties.setApiKey("test-key");
    LlmProvider provider = mock(LlmProvider.class);
    var started = new CountDownLatch(1);
    var release = new CountDownLatch(1);
    when(provider.probe()).thenAnswer(invocation -> {
      started.countDown();
      assertTrue(release.await(5, TimeUnit.SECONDS));
      return true;
    });
    AiAvailabilityService service = new AiAvailabilityService(properties, provider);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var probe = executor.submit(service::getStatus);
      assertTrue(started.await(2, TimeUnit.SECONDS));
      executor.submit(() -> service.recordFailure(new LlmProviderException(
          LlmProviderException.Failure.RATE_LIMITED, Duration.ofHours(1)))).get(2, TimeUnit.SECONDS);

      release.countDown();
      assertEquals(AiAvailabilityService.Status.RATE_LIMITED, probe.get(2, TimeUnit.SECONDS).status());
      assertEquals(AiAvailabilityService.Status.RATE_LIMITED, service.getStatus().status());
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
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
