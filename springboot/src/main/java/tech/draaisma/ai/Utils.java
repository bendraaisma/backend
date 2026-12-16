package tech.draaisma.ai;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

import com.openai.core.http.Headers;
import com.openai.errors.OpenAIException;
import com.openai.errors.OpenAIServiceException;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

@UtilityClass
@Slf4j
class Utils {
  private final Pattern GROQ_RESET = Pattern.compile(ConstantsUtil.GROQ_RESET_PATTERN);

  List<Message> toMessages(List<AiChatMessage> history) {
    return history.stream().map(Utils::toMessage).toList();
  }

  private Message toMessage(AiChatMessage message) {
    return message.role().equals(ConstantsUtil.ASSISTANT_ROLE)
        ? new AssistantMessage(message.content())
        : new UserMessage(message.content());
  }

  <T> T invoke(Supplier<T> action) {
    try {
      return action.get();
    } catch (OpenAIServiceException exception) {
      log.warn("AI provider returned HTTP status {}.", exception.statusCode());
      throw providerFailure(exception);
    } catch (OpenAIException exception) {
      log.warn("AI provider request failed: {}.", exception.getClass().getSimpleName());
      throw new LlmProviderException(LlmProviderException.Failure.UNAVAILABLE, null);
    }
  }

  private LlmProviderException providerFailure(OpenAIServiceException exception) {
    if (exception.statusCode() != 429) {
      return new LlmProviderException(LlmProviderException.Failure.UNAVAILABLE, null);
    }

    String body = exception.code().orElse("") + " "
        + exception.type().orElse("") + " " + exception.getMessage();
    body = body.toLowerCase(Locale.ROOT);
    if (isQuotaExceeded(body)) {
      return new LlmProviderException(LlmProviderException.Failure.QUOTA_EXCEEDED, null);
    }

    return new LlmProviderException(LlmProviderException.Failure.RATE_LIMITED, parseRetryAfter(exception.headers()));
  }

  private boolean isQuotaExceeded(String body) {
    return body.contains(ConstantsUtil.INSUFFICIENT_QUOTA)
        || body.contains(ConstantsUtil.QUOTA_EXCEEDED)
        || body.contains(ConstantsUtil.DAILY_LIMIT)
        || body.contains(ConstantsUtil.BILLING);
  }

  private Duration parseRetryAfter(Headers headers) {
    String value = firstHeader(headers, ConstantsUtil.RETRY_AFTER_HEADER);
    if (value == null) {
      value = firstHeader(headers, ConstantsUtil.GROQ_RESET_HEADER);
    }
    if (value == null) {
      return null;
    }
    try {
      return bounded(Duration.ofSeconds(Math.max(1, Long.parseLong(value))));
    } catch (NumberFormatException _) {
      return parseResetOrDate(value);
    }
  }

  private Duration parseResetOrDate(String value) {
    Matcher matcher = GROQ_RESET.matcher(value);
    if (matcher.matches() && (matcher.group(1) != null || matcher.group(2) != null)) {
      try {
        long minutes = matcher.group(1) == null ? 0 : Long.parseLong(matcher.group(1));
        double seconds = matcher.group(2) == null ? 0 : Double.parseDouble(matcher.group(2));
        long milliseconds = minutes * 60_000L + (long) (seconds * 1000);
        return bounded(Duration.ofMillis(Math.max(1000, milliseconds)));
      } catch (NumberFormatException | ArithmeticException ignored) {
        return null;
      }
    }
    try {
      Instant retryAt = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
      return bounded(Duration.between(Instant.now(), retryAt));
    } catch (DateTimeParseException | ArithmeticException ignored) {
      return null;
    }
  }

  private String firstHeader(Headers headers, String name) {
    List<String> values = headers.values(name);
    return values.isEmpty() ? null : values.getFirst();
  }

  private Duration bounded(Duration retryAfter) {
    if (retryAfter.isNegative() || retryAfter.isZero()) {
      return Duration.ofSeconds(1);
    }
    return retryAfter.compareTo(Duration.ofDays(1)) > 0 ? Duration.ofDays(1) : retryAfter;
  }
}
