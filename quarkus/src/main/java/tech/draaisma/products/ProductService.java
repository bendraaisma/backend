package tech.draaisma.products;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ProductService {
  @Inject
  ProductRepository productRepository;

  @Transactional(Transactional.TxType.SUPPORTS)
  public List<Product> getProducts() {
    return productRepository.findAllByOrderByIdAsc();
  }
}
