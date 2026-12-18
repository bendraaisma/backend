package tech.draaisma.products;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ProductsResourceTest {
  @Test
  void openApiAndSwaggerUiAreAvailable() throws IOException {
    given().redirects().follow(false).when().get("/").then()
        .statusCode(302).header("Location", endsWith("/q/swagger-ui/"));
    String document = given()
        .accept("application/json")
        .when()
        .get("/q/openapi?format=json")
        .then()
        .statusCode(200)
        .body("info.title", equalTo("Showcase Product Catalogue API"))
        .body("info.version", equalTo("1.2.0"))
        .body("paths.'/api/products'.get.operationId", equalTo("listProducts"))
        .body("paths.'/api/products'.get.tags[0]", equalTo("Products"))
        .extract().asString();
    Files.writeString(Path.of("target/openapi.generated.json"), document);
    given().when().get("/q/swagger-ui/").then().statusCode(200);
  }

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
