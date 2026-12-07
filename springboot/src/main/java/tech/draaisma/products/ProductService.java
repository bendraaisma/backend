package tech.draaisma.products;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/** Provides read-only operations for product catalogue data. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
public class ProductService {
  private final ProductRepository productRepository;

  /** Loads all products ordered by their IDs. */
  public List<Product> getProducts() {
    return productRepository.findAllByOrderByIdAsc();
  }
}
