package tech.draaisma.products;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products")
public class ProductsController {
  private final ProductService productService;

  @GetMapping
  @Operation(operationId = "listProducts", summary = "List products",
      description = "Returns the complete catalogue in ascending product ID order.")
  @ApiResponse(responseCode = "200", description = "The catalogue, which may be empty.",
      content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Product.class)),
          examples = @ExampleObject(value = """
              [{"id":1,"title":"Example product","price":19.95,"description":"An example catalogue item.",
                "category":"accessories","image":"example.png","rating":{"rate":4.5,"count":10}}]
              """)))
  @ApiResponse(responseCode = "default", description = "An unexpected server error. Error bodies vary by backend.",
      content = @Content)
  public List<Product> getProducts() {
    return productService.getProducts();
  }
}
