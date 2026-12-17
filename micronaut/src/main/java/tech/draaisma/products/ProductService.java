package tech.draaisma.products;

import java.util.List;

import jakarta.inject.Singleton;
import io.micronaut.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Singleton
@RequiredArgsConstructor
public class ProductService {
  private final ProductRepository productRepository;

  @Transactional
  public List<Product> getProducts() {
    return productRepository.findAllByOrderByIdAsc();
  }
}
