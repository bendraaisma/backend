package tech.draaisma.products;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;

@MicronautTest
class ProductControllerTest {
  @Inject
  @Client("/")
  HttpClient client;

  @Test
  void getProductsReturnsProductsInApiFormatOrderedById() {
    HttpResponse<String> response = client.toBlocking()
        .exchange(HttpRequest.GET("/api/products"), String.class);

    assertEquals(HttpStatus.OK, response.getStatus());
    assertEquals("application/json", response.getContentType().orElseThrow().getName());

    String body = response.body();
    assertNotNull(body);
    assertTrue(body.contains("\"id\":1"));
    assertTrue(body.contains("\"title\":\"HSQL test product\""));
    assertTrue(body.contains("\"price\":12.5"));
    assertTrue(body.contains("\"description\":\"Seeded by Flyway\""));
    assertTrue(body.contains("\"category\":\"test category\""));
    assertTrue(body.contains("\"image\":\"https://example.test/product-1.png\""));
    assertTrue(body.contains("\"rating\":{\"rate\":4.50,\"count\":7}")
        || body.contains("\"rating\":{\"rate\":4.5,\"count\":7}"));
    assertFalse(body.contains("ratingRate"));
    assertFalse(body.contains("ratingCount"));
    assertTrue(body.indexOf("HSQL test product") < body.indexOf("Second HSQL product"));
  }
}
