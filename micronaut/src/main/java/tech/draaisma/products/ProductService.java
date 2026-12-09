package tech.draaisma.products;

import java.util.List;

import jakarta.inject.Singleton;
import io.micronaut.transaction.annotation.Transactional;

@Singleton
public class ProductService {
  private final ProductRepository productRepository;

  public ProductService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Transactional
  public List<Product> getProducts() {
    return productRepository.findAllByOrderByIdAsc();
  }
}
