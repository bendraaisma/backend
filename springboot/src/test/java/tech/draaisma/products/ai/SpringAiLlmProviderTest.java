package tech.draaisma.products.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.openai.core.http.Headers;
import com.openai.errors.OpenAIException;
import com.openai.errors.OpenAIServiceException;

class SpringAiLlmProviderTest {
  @Test
  void probeAcceptsACompletionWithoutTextButRejectsMissingCompletions() {
    ChatClient client = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    ChatResponse reasoningOnly = new ChatResponse(List.of(new Generation(AssistantMessage.builder().build())));
    when(client.prompt()
        .options(org.mockito.ArgumentMatchers.any())
        .user(org.mockito.ArgumentMatchers.anyString())
        .call()
        .chatResponse())
        .thenReturn(reasoningOnly, new ChatResponse(List.of()), null);
    SpringAiLlmProvider provider = new SpringAiLlmProvider(client);

    assertTrue(provider.probe());
    assertFalse(provider.probe());
    assertFalse(provider.probe());
  }

  @Test
  void mapsRateLimitsAndRetryAfterToAvailabilityFailures() {
    ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    OpenAIServiceException rateLimit = serviceException(429, Optional.empty(), "Rate limit reached", "3");
    when(chatClient.prompt()
        .system(org.mockito.ArgumentMatchers.anyString())
        .messages(org.mockito.ArgumentMatchers.anyList())
        .call()
        .entity(AiTopicClassification.class)).thenThrow(rateLimit);
    SpringAiLlmProvider provider = new SpringAiLlmProvider(chatClient);

    LlmProviderException exception = assertThrows(
        LlmProviderException.class,
        () -> provider.classify(List.of(new AiChatMessage("user", "Find a laptop."))));

    assertEquals(LlmProviderException.Failure.RATE_LIMITED, exception.getFailure());
    assertEquals(Duration.ofSeconds(3), exception.getRetryAfter());
  }

  @Test
  void parsesGroqResetHeaderWhenRetryAfterIsMissing() {
    OpenAIServiceException failure = serviceException(429, Optional.empty(), "Rate limit reached", null);
    when(failure.headers().values("x-ratelimit-reset-requests")).thenReturn(List.of("2m3.5s"));

    assertEquals(Duration.ofMillis(123_500), classifyFailure(failure).getRetryAfter());
  }

  @Test
  void boundsRetryAfterAndFallsBackForInvalidHeaders() {
    assertEquals(Duration.ofDays(1),
        classifyFailure(serviceException(429, Optional.empty(), "Rate limit reached", "999999")).getRetryAfter());
    assertEquals(Duration.ofSeconds(1),
        classifyFailure(serviceException(429, Optional.empty(), "Rate limit reached",
            "Sat, 1 Jan 2000 00:00:00 GMT")).getRetryAfter());
    assertNull(
        classifyFailure(serviceException(429, Optional.empty(), "Rate limit reached", "invalid")).getRetryAfter());
  }

  @Test
  void identifiesQuotaExhaustionAndProviderFailures() {
    ChatClient quotaClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    OpenAIServiceException quotaFailure = serviceException(
        429, Optional.of("insufficient_quota"), "Daily limit reached", null);
    when(quotaClient.prompt()
        .system(org.mockito.ArgumentMatchers.anyString())
        .messages(org.mockito.ArgumentMatchers.anyList())
        .call()
        .entity(AiTopicClassification.class)).thenThrow(quotaFailure);

    LlmProviderException quotaException = assertThrows(
        LlmProviderException.class,
        () -> new SpringAiLlmProvider(quotaClient).classify(
            List.of(new AiChatMessage("user", "Find a laptop."))));
    assertEquals(LlmProviderException.Failure.QUOTA_EXCEEDED, quotaException.getFailure());

    ChatClient unavailableClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    OpenAIServiceException unavailableFailure = serviceException(
        503, Optional.empty(), "Provider unavailable", null);
    when(unavailableClient.prompt()
        .system(org.mockito.ArgumentMatchers.anyString())
        .messages(org.mockito.ArgumentMatchers.anyList())
        .call()
        .entity(AiTopicClassification.class)).thenThrow(unavailableFailure);

    LlmProviderException unavailableException = assertThrows(
        LlmProviderException.class,
        () -> new SpringAiLlmProvider(unavailableClient).classify(
            List.of(new AiChatMessage("user", "Find a laptop."))));
    assertEquals(LlmProviderException.Failure.UNAVAILABLE, unavailableException.getFailure());
  }

  @Test
  void logsHttpStatusWithoutProviderResponseDetails() {
    OpenAIServiceException failure = serviceException(401, Optional.empty(), "sensitive-provider-details", null);
    Logger logger = (Logger) LoggerFactory.getLogger(AiProviderUtils.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      classifyFailure(failure);

      assertEquals(1, appender.list.size());
      ILoggingEvent event = appender.list.getFirst();
      assertTrue(event.getFormattedMessage().contains("401"));
      assertFalse(event.getFormattedMessage().contains("sensitive-provider-details"));
      assertNull(event.getThrowableProxy());
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  @Test
  void logsProviderExceptionTypeWithoutExceptionDetails() {
    Logger logger = (Logger) LoggerFactory.getLogger(AiProviderUtils.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      assertThrows(LlmProviderException.class,
          () -> AiProviderUtils.invoke(() -> { throw new OpenAIException("sensitive-provider-details"); }));

      assertEquals(1, appender.list.size());
      ILoggingEvent event = appender.list.getFirst();
      assertTrue(event.getFormattedMessage().contains("OpenAIException"));
      assertFalse(event.getFormattedMessage().contains("sensitive-provider-details"));
      assertNull(event.getThrowableProxy());
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  private OpenAIServiceException serviceException(
      int status,
      Optional<String> code,
      String message,
      String retryAfter) {
    OpenAIServiceException exception = mock(OpenAIServiceException.class);
    Headers headers = mock(Headers.class);
    when(exception.statusCode()).thenReturn(status);
    when(exception.code()).thenReturn(code);
    when(exception.type()).thenReturn(Optional.empty());
    when(exception.headers()).thenReturn(headers);
    when(exception.getMessage()).thenReturn(message);
    when(headers.values("retry-after"))
        .thenReturn(retryAfter == null ? List.of() : List.of(retryAfter));
    when(headers.values("x-ratelimit-reset-requests")).thenReturn(List.of());
    return exception;
  }

  private LlmProviderException classifyFailure(OpenAIServiceException failure) {
    ChatClient client = mock(ChatClient.class, RETURNS_DEEP_STUBS);
    when(client.prompt()
        .system(org.mockito.ArgumentMatchers.anyString())
        .messages(org.mockito.ArgumentMatchers.anyList())
        .call()
        .entity(AiTopicClassification.class)).thenThrow(failure);
    return assertThrows(LlmProviderException.class,
        () -> new SpringAiLlmProvider(client).classify(
            List.of(new AiChatMessage("user", "Find a laptop."))));
  }
}
