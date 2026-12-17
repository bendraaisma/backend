package tech.draaisma.products;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class ProductService {
  private final ProductRepository productRepository;

  @Transactional(Transactional.TxType.SUPPORTS)
  public List<Product> getProducts() {
    return productRepository.findAllByOrderByIdAsc();
  }
}
