package tech.draaisma.products;

import java.util.List;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

@Path("/api/products")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
@Tag(name = "Products")
public class ProductsResource {
  private final ProductService productService;

  @GET
  @Operation(operationId = "listProducts", summary = "List products",
      description = "Returns the complete catalogue in ascending product ID order.")
  @APIResponse(responseCode = "200", description = "The catalogue, which may be empty.",
      content = @Content(mediaType = "application/json",
          schema = @Schema(type = SchemaType.ARRAY, implementation = Product.class),
          examples = @ExampleObject(value = """
              [{"id":1,"title":"Example product","price":19.95,"description":"An example catalogue item.",
                "category":"accessories","image":"example.png","rating":{"rate":4.5,"count":10}}]
              """)))
  @APIResponse(responseCode = "default", description = "An unexpected server error. Error bodies vary by backend.")
  public List<Product> getProducts() {
    return productService.getProducts();
  }
}
