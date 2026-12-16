package tech.draaisma.products;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class ProductServiceTest {
  @Test
  void logsCatalogCountWithoutProductDetails() {
    ProductRepository repository = mock(ProductRepository.class);
    Product product = mock(Product.class);
    when(repository.findAllByOrderByIdAsc()).thenReturn(List.of(product));
    Logger logger = (Logger) LoggerFactory.getLogger(ProductService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      assertEquals(List.of(product), new ProductService(repository).getProducts());

      assertTrue(appender.list.stream().anyMatch(event -> event.getLevel() == Level.INFO
          && event.getFormattedMessage().contains("Retrieved 1 catalog products.")));
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }

  @Test
  void logsCatalogFailureWithoutSensitiveDetailsAndRethrows() {
    ProductRepository repository = mock(ProductRepository.class);
    var failure = new DataAccessResourceFailureException("private database details");
    when(repository.findAllByOrderByIdAsc()).thenThrow(failure);
    Logger logger = (Logger) LoggerFactory.getLogger(ProductService.class);
    ListAppender<ILoggingEvent> appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
    try {
      assertSame(failure, assertThrows(DataAccessResourceFailureException.class,
          () -> new ProductService(repository).getProducts()));

      assertTrue(appender.list.stream().anyMatch(event -> event.getLevel() == Level.ERROR
          && event.getFormattedMessage().contains("Product catalog retrieval failed")));
      assertFalse(appender.list.stream().anyMatch(event ->
          event.getFormattedMessage().contains("private") || event.getThrowableProxy() != null));
    } finally {
      logger.detachAppender(appender);
      appender.stop();
    }
  }
}
