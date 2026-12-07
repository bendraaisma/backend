package tech.draaisma.products;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Exposes read-only REST endpoints for the product catalogue. */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ProductRestController {
  private final ProductService productService;

  /** Returns the catalogue in ascending product ID order. */
  @GetMapping
  public List<Product> getProducts() {
    return productService.getProducts();
  }
}
