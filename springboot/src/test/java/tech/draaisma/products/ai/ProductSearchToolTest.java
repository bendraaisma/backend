package tech.draaisma.products.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import tech.draaisma.products.ProductRepository;
import tech.draaisma.products.ai.ProductSearchTool.InvalidToolArgumentsException;
import tech.draaisma.products.ai.ProductSearchTool.InvalidToolArgumentsException.Reason;

class ProductSearchToolTest {
  @Test
  void normalizationCanBeRepeatedWithoutChangingTheQuery() {
    var criteria = new ProductSearchCriteria("  10%_\\  ", " electronics ", null, null, null, null).normalized();

    assertEquals(criteria, criteria.normalized());
    assertEquals("10%_\\", criteria.query());
  }

  @Test
  void searchesWithNormalizedCriteria() {
    ProductRepository repository = mock(ProductRepository.class);
    ProductSearchTool tool = new ProductSearchTool(repository);

    tool.search(new ProductSearchCriteria("  10%_\\  ", "  electronics  ",
        null, new BigDecimal("42"), " PRICE_DESC ", null).normalized());

    verify(repository).searchCatalog("10\\%\\_\\\\", "electronics", null, new BigDecimal("42"),
        PageRequest.of(0, 5, Sort.by("price").descending().and(Sort.by("id").ascending())));
  }

  @Test
  void rejectsInvalidCriteria() {
    ProductSearchTool tool = new ProductSearchTool(mock(ProductRepository.class));
    record InvalidCase(ProductSearchCriteria criteria, Reason reason) {}
    List<InvalidCase> invalid = List.of(
        new InvalidCase(new ProductSearchCriteria("x".repeat(301), null, null, null, null, null), Reason.QUERY_TOO_LONG),
        new InvalidCase(new ProductSearchCriteria(null, "x".repeat(101), null, null, null, null), Reason.CATEGORY_TOO_LONG),
        new InvalidCase(new ProductSearchCriteria(null, null, null, null, "x".repeat(21), null), Reason.SORT_TOO_LONG),
        new InvalidCase(new ProductSearchCriteria(null, null, new BigDecimal("-1"), null, null, null), Reason.NEGATIVE_PRICE),
        new InvalidCase(new ProductSearchCriteria(null, null, BigDecimal.TEN, BigDecimal.ONE, null, null), Reason.INVALID_PRICE_RANGE),
        new InvalidCase(new ProductSearchCriteria(null, null, null, null, null, 0), Reason.INVALID_LIMIT),
        new InvalidCase(new ProductSearchCriteria(null, null, null, null, "unknown", null), Reason.INVALID_SORT));

    for (InvalidCase testCase : invalid) {
      InvalidToolArgumentsException exception = assertThrows(InvalidToolArgumentsException.class,
          () -> tool.search(testCase.criteria().normalized()));
      assertEquals(testCase.reason(), exception.reason());
    }
    assertThrows(NullPointerException.class, () -> tool.search(null));
  }

  @Test
  void logsSearchProgressWithoutCriteriaValues() {
    ProductSearchTool tool = new ProductSearchTool(mock(ProductRepository.class));
    Logger logger = (Logger) LoggerFactory.getLogger(ProductSearchTool.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      tool.search(new ProductSearchCriteria(
          "private search", "private category", null, new BigDecimal("42"), null, null).normalized());

      List<String> messages = appender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
      assertTrue(messages.stream().anyMatch(message -> message.contains("query=true")
          && message.contains("category=true") && message.contains("maxPrice=true")));
      assertTrue(appender.list.stream().anyMatch(event -> event.getLevel() == Level.INFO
          && event.getFormattedMessage().contains("Catalog search returned 0 products.")));
      assertFalse(messages.stream().anyMatch(message -> message.contains("private") || message.contains("42")));
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }
}
