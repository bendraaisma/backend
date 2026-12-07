package tech.draaisma.products;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ProductResourceTest {
  @Test
  void getProductsReturnsSeededProductsInApiFormat() {
    given()
        .when()
        .get("/api/products")
        .then()
        .statusCode(200)
        .contentType("application/json")
        .body("$", hasSize(20))
        .body("[0].id", equalTo(1))
        .body("[0].title", equalTo("Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops"))
        .body("[0].category", equalTo("men's clothing"))
        .body("[0].rating.rate", equalTo(3.9f))
        .body("[0].rating.count", equalTo(120))
        .body("[19].id", equalTo(20));
  }
}
