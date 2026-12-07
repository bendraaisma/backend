package tech.draaisma.products;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/products")
@Produces(MediaType.APPLICATION_JSON)
public class ProductResource {
  @Inject
  ProductService productService;

  @GET
  public List<Product> getProducts() {
    return productService.getProducts();
  }
}
