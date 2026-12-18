package tech.draaisma.products;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpHeaders;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;

@MicronautTest
class ProductsControllerTest {
  @Inject
  @Client("/")
  HttpClient client;

  @Test
  void openApiAndSwaggerUiAreAvailable() {
    HttpResponse<?> redirect = client.toBlocking().exchange(HttpRequest.GET("/"));
    assertEquals(HttpStatus.FOUND, redirect.getStatus());
    assertEquals("/swagger-ui/index.html", redirect.getHeaders().get(HttpHeaders.LOCATION));
    String document = client.toBlocking().retrieve("/swagger/showcase-product-catalogue-api-1.2.0.json");
    assertTrue(document.contains("\"operationId\":\"listProducts\""));
    assertTrue(document.contains("\"tags\":[\"Products\"]"));
    assertTrue(document.contains("\"Rating\":{"));
    assertTrue(document.contains("#/components/schemas/Rating"));
    assertFalse(document.contains("Product.Rating"));
    assertTrue(document.contains("\"additionalProperties\":false"));
    assertTrue(document.contains("\"summary\":\"List products\""));
    assertTrue(document.contains("\"default\":{\"description\":\"An unexpected server error."));
    String ui = client.toBlocking().retrieve("/swagger-ui/index.html");
    assertTrue(ui.contains("SwaggerUIBundle"));
    assertNotNull(client.toBlocking().retrieve("/swagger-ui/res/swagger-ui.css"));
  }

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
