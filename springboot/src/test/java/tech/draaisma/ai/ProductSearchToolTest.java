package tech.draaisma.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import tech.draaisma.products.ProductRepository;
import tools.jackson.databind.ObjectMapper;

class ProductSearchToolTest {
  @Test
  void logsSearchProgressWithoutCriteriaValues() {
    ProductSearchTool tool = new ProductSearchTool(mock(ProductRepository.class));
    Logger logger = (Logger) LoggerFactory.getLogger(ProductSearchTool.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      tool.search(new ObjectMapper().readTree(
          "{\"query\":\"private search\",\"category\":\"private category\",\"maxPrice\":42}"));

      List<String> messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
      assertTrue(messages.stream().anyMatch(message -> message.contains("query=true")
          && message.contains("category=true") && message.contains("maxPrice=true")));
      assertTrue(messages.stream().anyMatch(message -> message.contains("returned 0 products")));
      assertFalse(messages.stream().anyMatch(message -> message.contains("private") || message.contains("42")));
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }
}
