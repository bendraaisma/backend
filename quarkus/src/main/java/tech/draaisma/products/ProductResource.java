package tech.draaisma.products;

import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

@Path("/api/products")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ProductResource {
  private final ProductService productService;

  @GET
  public List<Product> getProducts() {
    return productService.getProducts();
  }
}
