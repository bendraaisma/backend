package tech.draaisma.products;

import java.util.List;

import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;

@Controller("/api/products")
@ExecuteOn(TaskExecutors.BLOCKING)
public class ProductController {
  private final ProductService productService;

  public ProductController(ProductService productService) {
    this.productService = productService;
  }

  @Get
  public List<Product> getProducts() {
    return productService.getProducts();
  }
}
