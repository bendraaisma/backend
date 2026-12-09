package tech.draaisma.products;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ProductResourceTest {
  @Test
  void getProductsReturnsHsqlTestProductsInApiFormat() {
    given()
        .when()
        .get("/api/products")
        .then()
        .statusCode(200)
        .contentType("application/json")
        .body("$", hasSize(2))
        .body("[0].id", equalTo(1))
        .body("[0].title", equalTo("HSQL test product"))
        .body("[0].category", equalTo("test category"))
        .body("[0].rating.rate", equalTo(4.5f))
        .body("[0].rating.count", equalTo(7))
        .body("[1].id", equalTo(2))
        .body("[1].title", equalTo("Second HSQL product"))
        .body("[1].category", equalTo("another test category"));
  }
}
